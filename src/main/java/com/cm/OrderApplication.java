package com.cm;

import quickfix.Application;
import quickfix.Message;
import quickfix.SessionID;
import quickfix.DoNotSend;
import quickfix.FieldNotFound;
import quickfix.IncorrectDataFormat;
import quickfix.IncorrectTagValue;
import quickfix.RejectLogon;
import quickfix.Session;
import quickfix.UnsupportedMessageType;
import quickfix.field.AvgPx;
import quickfix.field.ClOrdID;
import quickfix.field.CumQty;
import quickfix.field.ExecID;
import quickfix.field.ExecType;
import quickfix.field.LastPx;
import quickfix.field.LastQty;
import quickfix.field.LeavesQty;
import quickfix.field.MsgType;
import quickfix.field.OrdStatus;
import quickfix.field.OrderID;
import quickfix.field.OrderQty;
import quickfix.field.Price;
import quickfix.field.PossDupFlag;
import quickfix.field.Side;
import quickfix.field.Symbol;
import java.util.Map;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.BlockingQueue;

public class OrderApplication implements Application {
    private OrderBroadcaster broadcaster;
    private BlockingQueue<Object> dbQueue;
    private final Map<String, Security> validSecurities;
    private final Map<String, OrderBook> orderBooks;
    private final double optionStrike;
    private final double optionRiskFreeRate;
    private final double optionVolatility;
    private final double optionTimeToMaturityYears;

    public OrderApplication(OrderBroadcaster broadcaster, BlockingQueue<Object> dbQueue) {
        this.broadcaster = broadcaster;
        this.dbQueue = dbQueue;
        this.validSecurities = new ConcurrentHashMap<>();
        this.orderBooks = new ConcurrentHashMap<>();
        this.optionStrike = Double.parseDouble(System.getenv().getOrDefault("OPTION_STRIKE", "100.0"));
        this.optionRiskFreeRate = Double.parseDouble(System.getenv().getOrDefault("OPTION_RISK_FREE_RATE", "0.05"));
        this.optionVolatility = Double.parseDouble(System.getenv().getOrDefault("OPTION_VOLATILITY", "0.2"));
        this.optionTimeToMaturityYears = Double
                .parseDouble(System.getenv().getOrDefault("OPTION_TIME_TO_MATURITY", "1.0"));
        preloadSecurityMaster();
    }

    private void preloadSecurityMaster() {
        // Keep a small in-memory baseline for low-latency validation even when DB is
        // down.
        validSecurities.put("GOOG", new Security("GOOG", "CS", "Alphabet Inc.", null, 1));
        validSecurities.put("MSFT", new Security("MSFT", "CS", "Microsoft Corp.", null, 1));
        validSecurities.put("IBM", new Security("IBM", "CS", "IBM Corp.", null, 1));

        if (Boolean.getBoolean("cm.skipDbLoad")) {
            System.out.println("Skipping DB security master load (cm.skipDbLoad=true)");
            System.out.println("Loaded securities: " + validSecurities.keySet());
            return;
        }

        Map<String, Security> dbSecurities = DatabaseManager.loadSecurityMaster();
        if (!dbSecurities.isEmpty()) {
            validSecurities.clear();
            validSecurities.putAll(dbSecurities);
        }
        System.out.println("Loaded securities: " + validSecurities.keySet());
    }

    @Override
    public void onCreate(SessionID sessionId) {
        System.out.println("Session Created: " + sessionId);
    }

    @Override
    public void onLogon(SessionID sessionId) {
        System.out.println("LOGON Success: " + sessionId);
    }

    @Override
    public void onLogout(SessionID sessionId) {
        System.out.println("LOGOUT: " + sessionId);
    }

    @Override
    public void toAdmin(Message message, SessionID sessionId) {
        // Used for administrative messages (Heartbeats, Logons)
    }

    @Override
    public void fromAdmin(Message message, SessionID sessionId) throws FieldNotFound,
            IncorrectDataFormat, IncorrectTagValue, RejectLogon {
        String adminType = message.getHeader().getString(MsgType.FIELD);
        if (MsgType.RESEND_REQUEST.equals(adminType)) {
            System.out.println("FIX RECOVERY: ResendRequest received for session " + sessionId + " -> " + message);
            return;
        }

        if (MsgType.SEQUENCE_RESET.equals(adminType)) {
            System.out.println("FIX RECOVERY: SequenceReset received for session " + sessionId + " -> " + message);
            return;
        }

        if (MsgType.LOGON.equals(adminType) || MsgType.LOGOUT.equals(adminType)
                || MsgType.HEARTBEAT.equals(adminType) || MsgType.TEST_REQUEST.equals(adminType)) {
            if (message.isSetField(PossDupFlag.FIELD) && message.getBoolean(PossDupFlag.FIELD)) {
                System.out.println(
                        "FIX RECOVERY: PossDup admin replay observed for session " + sessionId + " -> " + message);
            }
        }
    }

    @Override
    public void toApp(Message message, SessionID sessionId) throws DoNotSend {
        // Outgoing business messages
    }

    @Override
    public void fromApp(Message message, SessionID sessionId) throws FieldNotFound,
            IncorrectDataFormat, IncorrectTagValue, UnsupportedMessageType {
        // 1. Identify Message Type
        String msgType = message.getHeader().getString(MsgType.FIELD);
        if (msgType.equals(MsgType.ORDER_SINGLE)) {
            processNewOrder(message, sessionId);
        } else {
            System.out.println("Received unknown message type: " + msgType);
        }
    }

    private void processNewOrder(Message message, SessionID sessionId) {
        try {
            // 2. Extract Fields using QuickFIX types
            String clOrdId = message.getString(ClOrdID.FIELD);
            String symbol = message.getString(Symbol.FIELD);
            char side = message.getChar(Side.FIELD);
            double qty = message.getDouble(OrderQty.FIELD);
            double price = message.getDouble(Price.FIELD);
            String orderId = "GEN_" + System.currentTimeMillis();
            System.out.printf("ORDER RECEIVED: ID=%s Side=%s Sym=%s Px=%.2f Qty=%.0f%n",
                    clOrdId, (side == '1' ? "BUY" : "SELL"), symbol, price, qty);

            if (!validSecurities.containsKey(symbol)) {
                sendReject(message, sessionId, "Unknown Security Symbol: " + symbol);
                return;
            }

            // Keep one server-side order ID across FIX response, UI, and DB.
            Order order = new Order(orderId, clOrdId, symbol, side, price, qty, "NEW");

            // 3. Validation (Simple Rule: Price and Qty must be positive)
            if (qty <= 0 || price <= 0) {
                sendReject(message, sessionId, "Invalid Price or Qty");
            } else {
                OrderBook orderBook = orderBooks.computeIfAbsent(symbol, OrderBook::new);
                Order workingOrder = new Order(orderId, clOrdId, symbol, side, price, qty, "NEW");
                // For FIX lifecycle correctness, send NEW first and then TRADE updates.
                acceptOrder(message, sessionId, orderId);
                List<Execution> trades = orderBook.match(workingOrder);
                // Persist the incoming order first so execution FK(order_id) is always valid.
                dbQueue.offer(order);
                double cumulativeQty = 0.0;
                for (Execution trade : trades) {
                    cumulativeQty += trade.getExecQty();
                    System.out.printf(
                            "TRADE EXECUTED: Sym=%s Qty=%d Px=%.2f (resting price)%n",
                            trade.getSymbol(),
                            trade.getExecQty(),
                            trade.getExecPrice());
                    broadcaster.broadcastTrade(trade);
                    double optionPrice = BlackScholes.callPrice(
                            trade.getExecPrice(),
                            optionStrike,
                            optionTimeToMaturityYears,
                            optionRiskFreeRate,
                            optionVolatility);
                    String optionCode = trade.getSymbol() + "_JAN_" + (int) optionStrike + "_CALL";
                    broadcaster.broadcastOptionUpdate(optionCode, trade.getExecPrice(), optionPrice);
                    dbQueue.offer(trade);
                    sendFillReport(trade, sessionId, clOrdId, qty, cumulativeQty);
                }
                broadcaster.broadcastOrder(order);
            }
        } catch (FieldNotFound e) {
            e.printStackTrace();
        }
    }

    private void acceptOrder(Message request, SessionID sessionId, String orderId) {
        try {
            // Create an ExecutionReport (MsgType = 8)
            quickfix.fix44.ExecutionReport ack = new quickfix.fix44.ExecutionReport();
            // Mandatory Fields mapping
            ack.set(new OrderID(orderId));
            ack.set(new ExecID("EXEC_" + System.currentTimeMillis()));
            ack.set(new ClOrdID(request.getString(ClOrdID.FIELD))); // Echo back the Client's ID
            ack.set(new Symbol(request.getString(Symbol.FIELD)));
            ack.set(new Side(request.getChar(Side.FIELD)));
            // Status fields: "New"
            ack.set(new ExecType(ExecType.NEW));
            ack.set(new OrdStatus(OrdStatus.NEW));
            // Quantity accounting
            ack.set(new LeavesQty(request.getDouble(OrderQty.FIELD)));
            ack.set(new CumQty(0));
            ack.set(new AvgPx(0));
            // Send back to the specific session
            Session.sendToTarget(ack, sessionId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendReject(Message request, SessionID sessionId, String reason) {
        try {
            // Create an ExecutionReport (MsgType = 8) with rejection
            quickfix.fix44.ExecutionReport reject = new quickfix.fix44.ExecutionReport();
            // Mandatory Fields mapping
            reject.set(new OrderID("GEN_" + System.currentTimeMillis())); // Server generated ID
            reject.set(new ExecID("EXEC_" + System.currentTimeMillis()));
            reject.set(new ClOrdID(request.getString(ClOrdID.FIELD))); // Echo back the Client's ID
            reject.set(new Symbol(request.getString(Symbol.FIELD)));
            reject.set(new Side(request.getChar(Side.FIELD)));
            // Status fields: "Rejected"
            reject.set(new ExecType(ExecType.REJECTED));
            reject.set(new OrdStatus(OrdStatus.REJECTED));
            // Quantity accounting
            reject.set(new LeavesQty(0));
            reject.set(new CumQty(0));
            reject.set(new AvgPx(0));
            System.out.println("ORDER REJECTED: " + reason);
            // Send back to the specific session
            Session.sendToTarget(reject, sessionId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendFillReport(Execution trade, SessionID sessionId, String clOrdId, double originalQty,
            double cumulativeQty) {
        try {
            double leavesQty = Math.max(0, originalQty - cumulativeQty);
            quickfix.fix44.ExecutionReport fixTrade = new quickfix.fix44.ExecutionReport();
            fixTrade.set(new OrderID(trade.getOrderId()));
            fixTrade.set(new ExecID(trade.getExecId()));
            fixTrade.set(new ClOrdID(clOrdId));
            fixTrade.set(new ExecType(ExecType.TRADE));
            fixTrade.set(new OrdStatus(leavesQty == 0 ? OrdStatus.FILLED : OrdStatus.PARTIALLY_FILLED));
            fixTrade.set(new Symbol(trade.getSymbol()));
            fixTrade.set(new Side(trade.getSide()));
            fixTrade.set(new LastPx(trade.getExecPrice()));
            fixTrade.set(new LastQty(trade.getExecQty()));
            fixTrade.set(new CumQty(cumulativeQty));
            fixTrade.set(new LeavesQty(leavesQty));
            fixTrade.set(new AvgPx(trade.getExecPrice()));
            Session.sendToTarget(fixTrade, sessionId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}