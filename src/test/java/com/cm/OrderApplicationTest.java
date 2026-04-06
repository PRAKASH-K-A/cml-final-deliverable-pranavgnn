package com.cm;

import quickfix.*;
import quickfix.field.*;
import quickfix.fix44.NewOrderSingle;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class OrderApplicationTest {

    @BeforeEach
    void cleanupSessionData() throws IOException {
        System.setProperty("cm.skipDbLoad", "true");
        // Clean up FIX session data from previous runs
        deleteDirectory(new File("store"));
        deleteDirectory(new File("target/data/ordermatch"));
        deleteDirectory(new File("target/test-data"));
        deleteDirectory(new File("target/test-logs"));
    }

    private void deleteDirectory(File directory) throws IOException {
        if (directory.exists()) {
            Path pathToBeDeleted = directory.toPath();
            Files.walk(pathToBeDeleted)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        }
    }

    @Test
    void testAcceptorStartsAndAcceptsLogon() throws Exception {
        CountDownLatch initiatorLogon = new CountDownLatch(1);
        CountDownLatch executionReports = new CountDownLatch(3); // Two NEW reports + one TRADE fill
        CountDownLatch orderBroadcasts = new CountDownLatch(2); // BUY and SELL accepted orders
        CountDownLatch tradeBroadcasts = new CountDownLatch(1);
        CountDownLatch optionBroadcasts = new CountDownLatch(1);

        SessionSettings acceptorSettings = new SessionSettings("order-service.cfg");
        BlockingQueue<Object> persistenceQueue = new LinkedBlockingQueue<>();
        TestOrderBroadcaster testBroadcaster = new TestOrderBroadcaster(8081, orderBroadcasts, tradeBroadcasts,
                optionBroadcasts);
        OrderApplication acceptorApp = new OrderApplication(testBroadcaster, persistenceQueue); // Pass broadcaster
        SocketAcceptor acceptor = new SocketAcceptor(
                acceptorApp,
                new FileStoreFactory(acceptorSettings),
                acceptorSettings,
                new ScreenLogFactory(acceptorSettings),
                new DefaultMessageFactory());
        acceptor.start();

        try {
            Thread.sleep(500);

            SessionSettings initiatorSettings = createInitiatorSettings();
            TestApplication initiatorApp = new TestApplication(initiatorLogon, executionReports);
            SocketInitiator initiator = new SocketInitiator(
                    initiatorApp,
                    new FileStoreFactory(initiatorSettings),
                    initiatorSettings,
                    new ScreenLogFactory(initiatorSettings),
                    new DefaultMessageFactory());
            initiator.start();

            try {
                assertTrue(initiatorLogon.await(10, TimeUnit.SECONDS),
                        "Initiator should complete logon");

                // Get the session ID
                SessionID sessionID = new SessionID("FIX.4.4", "MINIFIX_CLIENT", "EXEC_SERVER");

                // Wait a bit for session to be fully established
                Thread.sleep(1000);

                // Send BUY order
                sendOrder(sessionID, "GOOG", Side.BUY, 150.50, 100);
                System.out.println("BUY order sent");

                // Wait a bit before sending second order
                Thread.sleep(500);

                // Send SELL order
                sendOrder(sessionID, "GOOG", Side.SELL, 150.50, 100);
                System.out.println("SELL order sent");

                // Wait for execution reports
                assertTrue(executionReports.await(10, TimeUnit.SECONDS),
                        "Should receive NEW + fill execution reports for matched orders");

                assertTrue(orderBroadcasts.await(10, TimeUnit.SECONDS),
                        "Should broadcast both accepted orders to the UI channel");
                assertTrue(tradeBroadcasts.await(10, TimeUnit.SECONDS),
                        "Should broadcast one trade update");
                assertTrue(optionBroadcasts.await(10, TimeUnit.SECONDS),
                        "Should broadcast one option pricing update");

                // Verify broadcasts
                assertEquals(2, testBroadcaster.getBroadcastedOrders().size(),
                        "Should have broadcasted 2 orders");
                assertEquals(1, testBroadcaster.getBroadcastedTrades().size(),
                        "Should have broadcasted 1 trade");
                assertEquals(1, testBroadcaster.getBroadcastedOptionUpdates().size(),
                        "Should have broadcasted 1 option quote");

                TestOrderBroadcaster.OptionUpdate update = testBroadcaster.getBroadcastedOptionUpdates().get(0);
                assertEquals("GOOG_JAN_100_CALL", update.optionSymbol);
                assertTrue(update.optionPrice > 0.0, "Option price must be positive");
                assertEquals(150.50, update.spotPrice, 0.01);

                Order firstOrder = testBroadcaster.getBroadcastedOrders().get(0);
                assertEquals("GOOG", firstOrder.getSymbol());
                assertEquals(Side.BUY, firstOrder.getSide());
                assertEquals(150.50, firstOrder.getPrice(), 0.01);
                assertEquals(100, firstOrder.getQuantity(), 0.01);

                Order secondOrder = testBroadcaster.getBroadcastedOrders().get(1);
                assertEquals("GOOG", secondOrder.getSymbol());
                assertEquals(Side.SELL, secondOrder.getSide());
                assertEquals(150.50, secondOrder.getPrice(), 0.01);
                assertEquals(100, secondOrder.getQuantity(), 0.01);

                long queuedOrders = persistenceQueue.stream().filter(item -> item instanceof Order).count();
                long queuedExecutions = persistenceQueue.stream().filter(item -> item instanceof Execution).count();
                assertTrue(queuedOrders >= 2, "Persistence queue must contain accepted orders");
                assertTrue(queuedExecutions >= 1, "Persistence queue must contain generated executions");

                System.out.println("Broadcast verification successful!");
                System.out.println("Both orders executed successfully!");
            } finally {
                initiator.stop();
            }
        } finally {
            acceptor.stop();
        }
    }

    @Test
    void testUnknownSymbolIsRejectedAndNotBroadcasted() throws Exception {
        CountDownLatch initiatorLogon = new CountDownLatch(1);
        CountDownLatch executionReports = new CountDownLatch(1);

        SessionSettings acceptorSettings = new SessionSettings("order-service.cfg");
        TestOrderBroadcaster testBroadcaster = new TestOrderBroadcaster(8082);
        OrderApplication acceptorApp = new OrderApplication(testBroadcaster,
                new java.util.concurrent.LinkedBlockingQueue<>());
        SocketAcceptor acceptor = new SocketAcceptor(
                acceptorApp,
                new FileStoreFactory(acceptorSettings),
                acceptorSettings,
                new ScreenLogFactory(acceptorSettings),
                new DefaultMessageFactory());
        acceptor.start();

        try {
            Thread.sleep(500);

            SessionSettings initiatorSettings = createInitiatorSettings();
            TestApplication initiatorApp = new TestApplication(initiatorLogon, executionReports);
            SocketInitiator initiator = new SocketInitiator(
                    initiatorApp,
                    new FileStoreFactory(initiatorSettings),
                    initiatorSettings,
                    new ScreenLogFactory(initiatorSettings),
                    new DefaultMessageFactory());
            initiator.start();

            try {
                assertTrue(initiatorLogon.await(10, TimeUnit.SECONDS),
                        "Initiator should complete logon");

                SessionID sessionID = new SessionID("FIX.4.4", "MINIFIX_CLIENT", "EXEC_SERVER");
                Thread.sleep(1000);

                String invalidOrderClOrdId = sendOrder(sessionID, "INVALID_SEC", Side.BUY, 123.45, 10);

                assertTrue(executionReports.await(10, TimeUnit.SECONDS),
                        "Should receive a reject execution report for unknown symbol");

                Character status = initiatorApp.getOrderStatus(invalidOrderClOrdId);
                assertNotNull(status, "Execution report status should be captured for invalid order");
                assertEquals(OrdStatus.REJECTED, status,
                        "Unknown symbol must be rejected for Week 6 security validation");

                assertEquals(0, testBroadcaster.getBroadcastedOrders().size(),
                        "Rejected unknown-symbol order should not be broadcast to UI");
            } finally {
                initiator.stop();
            }
        } finally {
            acceptor.stop();
        }
    }

    private String sendOrder(SessionID sessionID, String symbol, char side, double price, double quantity)
            throws FieldNotFound, SessionNotFound {
        NewOrderSingle order = new NewOrderSingle();
        String clOrdId = "ORD_" + System.nanoTime();

        // Required fields
        order.set(new ClOrdID(clOrdId));
        order.set(new Symbol(symbol));
        order.set(new Side(side));
        order.set(new OrderQty(quantity));
        order.set(new Price(price));
        order.set(new OrdType(OrdType.LIMIT));
        order.set(new HandlInst('1')); // Automated execution, private
        order.set(new TransactTime(LocalDateTime.now()));

        Session.sendToTarget(order, sessionID);
        return clOrdId;
    }

    private SessionSettings createInitiatorSettings() {
        SessionSettings settings = new SessionSettings();
        SessionID sessionID = new SessionID("FIX.4.4", "MINIFIX_CLIENT", "EXEC_SERVER");

        settings.setString("ConnectionType", "initiator");
        settings.setString("StartTime", "00:00:00");
        settings.setString("EndTime", "00:00:00");
        settings.setString("HeartBtInt", "30");
        settings.setString("FileStorePath", "target/test-data/client");
        settings.setString("FileLogPath", "target/test-logs/client");
        settings.setString(sessionID, "SocketConnectHost", "localhost");
        settings.setString(sessionID, "SocketConnectPort", "9876");

        return settings;
    }

    static class TestApplication implements Application {
        private final CountDownLatch logonLatch;
        private final CountDownLatch executionReportsLatch;
        private final AtomicInteger executionReportCount = new AtomicInteger(0);
        private final Map<String, Character> orderStatuses = new ConcurrentHashMap<>();

        TestApplication(CountDownLatch logonLatch, CountDownLatch executionReportsLatch) {
            this.logonLatch = logonLatch;
            this.executionReportsLatch = executionReportsLatch;
        }

        @Override
        public void onLogon(SessionID sessionID) {
            System.out.println("Test App: LOGON " + sessionID);
            logonLatch.countDown();
        }

        @Override
        public void onCreate(SessionID sessionID) {
            System.out.println("Test App: Session Created " + sessionID);
        }

        @Override
        public void onLogout(SessionID sessionID) {
            System.out.println("Test App: LOGOUT " + sessionID);
        }

        @Override
        public void toAdmin(Message message, SessionID sessionID) {
        }

        @Override
        public void fromAdmin(Message message, SessionID sessionID) {
        }

        @Override
        public void toApp(Message message, SessionID sessionID) {
            System.out.println("Test App: Sending message: " + message);
        }

        @Override
        public void fromApp(Message message, SessionID sessionID) {
            try {
                String msgType = message.getHeader().getString(MsgType.FIELD);
                if (MsgType.EXECUTION_REPORT.equals(msgType)) {
                    int count = executionReportCount.incrementAndGet();
                    String clOrdId = message.getString(ClOrdID.FIELD);
                    char ordStatus = message.getChar(OrdStatus.FIELD);
                    orderStatuses.put(clOrdId, ordStatus);
                    System.out.println("Test App: Received Execution Report #" + count +
                            " for Order: " + clOrdId +
                            " Status: " + ordStatus);
                    if (executionReportsLatch != null) {
                        executionReportsLatch.countDown();
                    }
                }
            } catch (FieldNotFound e) {
                System.err.println("Error processing message: " + e.getMessage());
            }
        }

        Character getOrderStatus(String clOrdId) {
            return orderStatuses.get(clOrdId);
        }
    }

    // Test broadcaster that captures broadcasted orders instead of sending over
    // WebSocket
    static class TestOrderBroadcaster extends OrderBroadcaster {
        static class OptionUpdate {
            final String optionSymbol;
            final double spotPrice;
            final double optionPrice;

            OptionUpdate(String optionSymbol, double spotPrice, double optionPrice) {
                this.optionSymbol = optionSymbol;
                this.spotPrice = spotPrice;
                this.optionPrice = optionPrice;
            }
        }

        private final List<Order> broadcastedOrders = new CopyOnWriteArrayList<>();
        private final List<Execution> broadcastedTrades = new CopyOnWriteArrayList<>();
        private final List<OptionUpdate> broadcastedOptionUpdates = new CopyOnWriteArrayList<>();
        private final CountDownLatch orderBroadcastLatch;
        private final CountDownLatch tradeBroadcastLatch;
        private final CountDownLatch optionBroadcastLatch;

        TestOrderBroadcaster(int port) {
            this(port, null, null, null);
        }

        TestOrderBroadcaster(int port, CountDownLatch orderBroadcastLatch, CountDownLatch tradeBroadcastLatch,
                CountDownLatch optionBroadcastLatch) {
            super(port);
            this.orderBroadcastLatch = orderBroadcastLatch;
            this.tradeBroadcastLatch = tradeBroadcastLatch;
            this.optionBroadcastLatch = optionBroadcastLatch;
        }

        @Override
        public void broadcastOrder(Order order) {
            broadcastedOrders.add(order);
            if (orderBroadcastLatch != null) {
                orderBroadcastLatch.countDown();
            }
            System.out.println("Test Broadcaster: Captured order for " + order.getSymbol());
        }

        @Override
        public void broadcastTrade(Execution execution) {
            broadcastedTrades.add(execution);
            if (tradeBroadcastLatch != null) {
                tradeBroadcastLatch.countDown();
            }
        }

        @Override
        public void broadcastOptionUpdate(String optionSymbol, double spotPrice, double optionPrice) {
            broadcastedOptionUpdates.add(new OptionUpdate(optionSymbol, spotPrice, optionPrice));
            if (optionBroadcastLatch != null) {
                optionBroadcastLatch.countDown();
            }
        }

        public List<Order> getBroadcastedOrders() {
            return broadcastedOrders;
        }

        public List<Execution> getBroadcastedTrades() {
            return broadcastedTrades;
        }

        public List<OptionUpdate> getBroadcastedOptionUpdates() {
            return broadcastedOptionUpdates;
        }

        @Override
        public void onOpen(WebSocket conn, ClientHandshake handshake) {
            // No-op for testing
        }

        @Override
        public void onMessage(WebSocket conn, String message) {
            // No-op for testing
        }

        @Override
        public void onStart() {
            // No-op for testing
        }

        @Override
        public void onClose(WebSocket conn, int code, String reason, boolean remote) {
            // No-op for testing
        }

        @Override
        public void onError(WebSocket conn, Exception ex) {
            // No-op for testing
        }
    }
}