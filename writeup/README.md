# CM Lab Compiled Report

## Submitted By

Pranav G Nayak <br>
Fintech A10 <br>
230958011

Date: 7th April 2026

## Week 1

I did not do week 1 as the requirements for CentOS changed and it was no longer compulsory, hence I chose not to install as it was too much of a hassle.

## Week 2

Date: 24th January 2026

### 1. order-service.cfg

```cfg
[DEFAULT]
ConnectionType=acceptor
StartTime=00:00:00
EndTime=00:00:00
HeartBtInt=30
SenderCompID=EXEC_SERVER
TargetCompID=MINIFIX_CLIENT
UseDataDictionary=Y
DataDictionary=FIX44.xml
FileStorePath=./store

[SESSION]
BeginString=FIX.4.4
SocketAcceptPort=9876
```

I had to additionally add `FileStorePath` as the project was not running without it configured.

### 2. Screenshot of Java Output

![Java Output](./assets/java-output.png)

### 3. Changing SenderCompID Analysis

I changed the `SenderCompID` from `MINIFIX_CLIENT` to `MINIFIX_CLIENT2` for analysis. When I tried to connect again on MiniFIX, I get "Connection closed  by remote peer".

![SenderCompID Analysis](./assets/sendercompid-analysis.png)

### Additional: MiniFIX config

![QuickFIX config](./assets/quickfix-config.png)

![QuickFIX connect](./assets/quickfix-connect.png)

### Additional: Unit Test

I have written a Unit Test to verify connection with the Fix simulator.

Code can be viewed [here](../src/test/java/com/cm/OrderApplicationTest.java).

#### Test Output

![Unit Test Output](./assets/unit-test-output.png)

### Additional: CI Pipeline

I have also written a .github workflow to run tests when code is pushed to the master branch. 

Workflow can be viewed [here](../.github/workflows/ci.yaml).

#### CI Runner Output

![CI Runner Output](./assets/ci-runner-output.png)

## Week 3

Date: 31st January 2026

### 1. processNewOrder() Method Logic

```java
private void processNewOrder(Message message, SessionID sessionId) {
    try {
        // 2. Extract Fields using QuickFIX types
        String clOrdId = message.getString(ClOrdID.FIELD);
        String symbol = message.getString(Symbol.FIELD);
        char side = message.getChar(Side.FIELD);
        double qty = message.getDouble(OrderQty.FIELD);
        double price = message.getDouble(Price.FIELD);
        System.out.printf("ORDER RECEIVED: ID=%s Side=%s Sym=%s Px=%.2f Qty=%.0f%n",
                clOrdId, (side == '1' ? "BUY" : "SELL"), symbol, price, qty);
        // 3. Validation (Simple Rule: Price and Qty must be positive)
        if (qty <= 0 || price <= 0) {
            sendReject(message, sessionId, "Invalid Price or Qty");
        } else {
            acceptOrder(message, sessionId);
        }
    } catch (FieldNotFound e) {
        e.printStackTrace();
    }
}
```

I had to additionally add `FileStorePath` as the project was not running without it configured.

### 2. MiniFIX "Trade/Order Blotter" Status Screenshot

![MiniFIX Order Blotter](./assets/minifix-order-blotter.png)

### 3. Reason to echo back CIOrdID in Response

`CIOrdID` is the client's unique identifier for their order. Echoing it back to the client allowed the client to match each ExecutionReport response with the order they sent. It is to combat the issue of asynchronous messaging nature of FIX protocol.

If we swap `CIOrdID` in response, the client will incorrectly associate the execution details with the wrong order. This causes their internal order tracking to become corrupted. This leads to possible incorrect position calculations, failed reconcilliation, and potentially also serious financial and regulatory consequences.

![SenderCompID Analysis](./assets/sendercompid-analysis.png)

### Additional: Unit Test

I have written a Unit Test to verify connection with the Fix simulator.

Code can be viewed [here](../src/test/java/com/cm/OrderApplicationTest.java).

#### Test Output

```
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.cm.OrderApplicationTest
SLF4J: Failed to load class "org.slf4j.impl.StaticLoggerBinder".
SLF4J: Defaulting to no-operation (NOP) logger implementation
SLF4J: See http://www.slf4j.org/codes.html#StaticLoggerBinder for further details.
<20260218-03:46:00, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Session FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT schedule is daily, 00:00:00-UTC - 00:00:00-UTC)
<20260218-03:46:00, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Created session: FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT)
Session Created: FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT
<20260218-03:46:01, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Session FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER schedule is daily, 00:00:00-UTC - 00:00:00-UTC)
<20260218-03:46:01, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Created session: FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER)
Test App: Session Created FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER
<20260218-03:46:01, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Configured socket addresses for session: [localhost/127.0.0.1:9876])
<20260218-03:46:01, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (MINA session created: local=/127.0.0.1:55114, class org.apache.mina.transport.socket.nio.NioSocketSession, remote=localhost/127.0.0.1:9876)
<20260218-03:46:02, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, outgoing> (8=FIX.4.49=8035=A34=149=MINIFIX_CLIENT52=20260218-03:46:02.45056=EXEC_SERVER98=0108=3010=136)
<20260218-03:46:02, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Initiated logon request)
<20260218-03:46:02, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=8035=A34=149=MINIFIX_CLIENT52=20260218-03:46:02.45056=EXEC_SERVER98=0108=3010=136)
<20260218-03:46:02, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Accepting session FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT from /127.0.0.1:55114)
<20260218-03:46:02, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Acceptor heartbeat set to 30 seconds)
<20260218-03:46:02, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Received logon)
<20260218-03:46:02, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Responding to Logon request)
<20260218-03:46:02, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=8035=A34=149=EXEC_SERVER52=20260218-03:46:02.55056=MINIFIX_CLIENT98=0108=3010=137)
LOGON Success: FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT
<20260218-03:46:02, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, incoming> (8=FIX.4.49=8035=A34=149=EXEC_SERVER52=20260218-03:46:02.55056=MINIFIX_CLIENT98=0108=3010=137)
<20260218-03:46:02, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Received logon)
Test App: LOGON FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER
Test App: Sending message: 8=FIX.4.49=15335=D34=249=MINIFIX_CLIENT52=20260218-03:46:03.66556=EXEC_SERVER11=ORD_177138636364821=138=10040=244=150.554=155=GOOG60=20260218-09:16:03.66510=071
<20260218-03:46:03, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, outgoing> (8=FIX.4.49=15335=D34=249=MINIFIX_CLIENT52=20260218-03:46:03.66556=EXEC_SERVER11=ORD_177138636364821=138=10040=244=150.554=155=GOOG60=20260218-09:16:03.66510=071)
BUY order sent
<20260218-03:46:03, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=15335=D34=249=MINIFIX_CLIENT52=20260218-03:46:03.66556=EXEC_SERVER11=ORD_177138636364821=138=10040=244=150.554=155=GOOG60=20260218-09:16:03.66510=071)
ORDER RECEIVED: ID=ORD_1771386363648 Side=BUY Sym=GOOG Px=150.50 Qty=100
<20260218-03:46:03, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=17335=834=249=EXEC_SERVER52=20260218-03:46:03.70256=MINIFIX_CLIENT6=011=ORD_177138636364814=017=EXEC_177138636370137=GEN_177138636370139=054=155=GOOG150=0151=10010=234)
<20260218-03:46:03, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, incoming> (8=FIX.4.49=17335=834=249=EXEC_SERVER52=20260218-03:46:03.70256=MINIFIX_CLIENT6=011=ORD_177138636364814=017=EXEC_177138636370137=GEN_177138636370139=054=155=GOOG150=0151=10010=234)
Test App: Received Execution Report #1 for Order: ORD_1771386363648 Status: 0
Test App: Sending message: 8=FIX.4.49=15335=D34=349=MINIFIX_CLIENT52=20260218-03:46:04.17956=EXEC_SERVER11=ORD_177138636417921=138=10040=244=150.554=255=GOOG60=20260218-09:16:04.17910=075
<20260218-03:46:04, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, outgoing> (8=FIX.4.49=15335=D34=349=MINIFIX_CLIENT52=20260218-03:46:04.17956=EXEC_SERVER11=ORD_177138636417921=138=10040=244=150.554=255=GOOG60=20260218-09:16:04.17910=075)
SELL order sent
<20260218-03:46:04, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=15335=D34=349=MINIFIX_CLIENT52=20260218-03:46:04.17956=EXEC_SERVER11=ORD_177138636417921=138=10040=244=150.554=255=GOOG60=20260218-09:16:04.17910=075)
ORDER RECEIVED: ID=ORD_1771386364179 Side=SELL Sym=GOOG Px=150.50 Qty=100
<20260218-03:46:04, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=17335=834=349=EXEC_SERVER52=20260218-03:46:04.18556=MINIFIX_CLIENT6=011=ORD_177138636417914=017=EXEC_177138636418437=GEN_177138636418439=054=255=GOOG150=0151=10010=254)
<20260218-03:46:04, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, incoming> (8=FIX.4.49=17335=834=349=EXEC_SERVER52=20260218-03:46:04.18556=MINIFIX_CLIENT6=011=ORD_177138636417914=017=EXEC_177138636418437=GEN_177138636418439=054=255=GOOG150=0151=10010=254)
Test App: Received Execution Report #2 for Order: ORD_1771386364179 Status: 0
Both orders executed successfully!
<20260218-03:46:04, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Initiated logout request)
<20260218-03:46:04, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, outgoing> (8=FIX.4.49=6835=534=449=MINIFIX_CLIENT52=20260218-03:46:04.41556=EXEC_SERVER10=111)
<20260218-03:46:04, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=6835=534=449=MINIFIX_CLIENT52=20260218-03:46:04.41556=EXEC_SERVER10=111)
<20260218-03:46:04, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Received logout request)
<20260218-03:46:04, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=6835=534=449=EXEC_SERVER52=20260218-03:46:04.41756=MINIFIX_CLIENT10=113)
<20260218-03:46:04, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Sent logout response)
<20260218-03:46:04, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, incoming> (8=FIX.4.49=6835=534=449=EXEC_SERVER52=20260218-03:46:04.41756=MINIFIX_CLIENT10=113)
<20260218-03:46:04, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Received logout response)
<20260218-03:46:04, FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER, event> (Disconnecting: Received logout response)
Test App: LOGOUT FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER
<20260218-03:46:04, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, event> (Disconnecting: Received logout request)
LOGOUT: FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.818 s -- in com.cm.OrderApplicationTest
[INFO] 
[INFO] Results:
[INFO]
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
```

### Additional: CI Pipeline

I have also written a .github workflow to run tests when code is pushed to the master branch. 

Workflow can be viewed [here](../.github/workflows/ci.yaml).

#### CI Runner Output

![CI Runner Output](./assets/ci-runner-output-2.png)

## Week 4

Date: 7th February 2026

https://github.com/user-attachments/assets/a271c562-8946-44cc-97b7-7fbc1b93c1b2

## Week 5

Date: 31st March 2026

### 1. Code Snippet: The OrderPersister run loop

Below is the code snippet for the `OrderPersister` run loop, which implements an asynchronous worker that takes orders from the queue and inserts them into the MySQL database.

```java
    @Override
    public void run() {
        System.out.println("Persistence Worker Started...");
        while (running) {
            try {
                // take() blocks until an item is available
                Order order = queue.take();
                DatabaseManager.insertOrder(order);
                System.out.println("Persisted Order: " + order.getClOrdID());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
```

### 2. Screenshot: Result of the SQL query showing populated data

![SQL Query Result](./assets/sql-result.png)

### 3. Analysis

#### Why did we use LinkedBlockingQueue?
We used `LinkedBlockingQueue` to decouple the high-throughput order ingestion engine from the relatively slow database insertion operations. Because it operates asynchronously in memory, the main FIX message loop does not have to wait for the slow disk-based database I/O to complete. The `LinkedBlockingQueue` grows dynamically allowing the system to handle temporary bursts in incoming traffic without choking or rejecting orders due to database latency constraints. 

#### What would happen if we used a queue with a fixed capacity (e.g., ArrayBlockingQueue) and the database went offline while orders kept coming?
If we used a tightly bounded queue like `ArrayBlockingQueue` with a fixed capacity and the database went offline (or slowed down significantly), the backend worker thread would stop pulling elements from the queue. Due to the high influx of trading orders, the queue would quickly fill up to its limit. 

Once the queue is full, the `.offer(...)` operation in the main latency-sensitive path either gets blocked, taking the entire Order Parsing and Acknowledgement pipeline offline, or fails to enqueue new items—leading to dropped or rejected orders during the outage and potentially crashing the trade engine due to backpressure. `LinkedBlockingQueue` offers more elasticity during temporary database slowdowns.

## Week 6

Date: 31st March 2026

### 1. ER Diagram: Orders, Executions, Security Master, Customer Master

![ER Diagram](./assets/erd.png)

### 2. Java Snippet: Preloading Security Master into memory

```java
private final Map<String, Security> validSecurities = new ConcurrentHashMap<>();

private void preloadSecurityMaster() {
    // Baseline fallback symbols to keep validation available even if DB is unavailable.
    validSecurities.put("GOOG", new Security("GOOG", "CS", "Alphabet Inc.", null, 1));
    validSecurities.put("MSFT", new Security("MSFT", "CS", "Microsoft Corp.", null, 1));
    validSecurities.put("IBM", new Security("IBM", "CS", "IBM Corp.", null, 1));

    Map<String, Security> dbSecurities = DatabaseManager.loadSecurityMaster();
    if (!dbSecurities.isEmpty()) {
        validSecurities.clear();
        validSecurities.putAll(dbSecurities);
    }
}

private void processNewOrder(Message message, SessionID sessionId) {
    String symbol = message.getString(Symbol.FIELD);
    if (!validSecurities.containsKey(symbol)) {
        sendReject(message, sessionId, "Unknown Security Symbol: " + symbol);
        return;
    }
    // Continue with normal order flow...
}
```

### 3. SQL: Executions table creation script

```sql
CREATE TABLE IF NOT EXISTS executions (
    exec_id VARCHAR(50) PRIMARY KEY,
    order_id VARCHAR(50),
    symbol VARCHAR(20),
    side CHAR(1),
    exec_qty INT,
    exec_price DECIMAL(15, 2),
    match_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order FOREIGN KEY (order_id) REFERENCES orders(order_id)
);
```

## Week 7

Date: 1st April 2026

### 1. Code: `matchOrder` logic

```java
private void matchOrder(Order incoming, NavigableMap<Double, List<Order>> oppositeSide, List<Execution> trades) {
    while (incoming.getQuantity() > 0 && !oppositeSide.isEmpty()) {
        double bestPrice = oppositeSide.firstKey();
        boolean isBuy = incoming.getSide() == '1';

        if (isBuy && incoming.getPrice() < bestPrice) {
            break;
        }
        if (!isBuy && incoming.getPrice() > bestPrice) {
            break;
        }

        List<Order> ordersAtLevel = oppositeSide.get(bestPrice);
        Order resting = ordersAtLevel.get(0); // time priority (FIFO)

        double tradeQty = Math.min(incoming.getQuantity(), resting.getQuantity());
        trades.add(new Execution(
                "EXEC_" + System.nanoTime(),
                incoming.getOrderId(),
                incoming.getSymbol(),
                incoming.getSide(),
                (int) tradeQty,
                bestPrice, // resting order price
                java.time.LocalDateTime.now()));

        incoming.reduceQty(tradeQty);
        resting.reduceQty(tradeQty);

        if (resting.getQuantity() == 0) {
            ordersAtLevel.remove(0);
            if (ordersAtLevel.isEmpty()) {
                oppositeSide.remove(bestPrice);
            }
        }
    }
}
```

### 2. Trace: Price-Time priority proof

Input:

1. Sell MSFT 100 @ 50.00 (Resting A)
2. Sell MSFT 100 @ 51.00 (Resting B)
3. Buy MSFT 150 @ 52.00 (Aggressive)

Output trace:

```
<20260401-14:41:00, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=13435=D49=MINIFIX_CLIENT56=EXEC_SERVER34=252=20260401-14:41:0011=53232830021=155=MSFT54=260=20260401-14:41:0040=244=5038=10010=223)
ORDER RECEIVED: ID=532328300 Side=SELL Sym=MSFT Px=50.00 Qty=100
<20260401-14:41:00, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=16535=834=249=EXEC_SERVER52=20260401-14:41:00.79156=MINIFIX_CLIENT6=011=53232830014=017=EXEC_177505446078737=GEN_177505446059839=054=255=MSFT150=0151=10010=221)
Persisted Order: 532328300
<20260401-14:41:14, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=6435=049=MINIFIX_CLIENT56=EXEC_SERVER34=352=20260401-14:41:1410=149)
<20260401-14:41:24, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=13435=D49=MINIFIX_CLIENT56=EXEC_SERVER34=452=20260401-14:41:2411=53232830121=155=MSFT54=260=20260401-14:41:2440=244=5138=10010=239)
ORDER RECEIVED: ID=532328301 Side=SELL Sym=MSFT Px=51.00 Qty=100
<20260401-14:41:24, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=16535=834=349=EXEC_SERVER52=20260401-14:41:24.83056=MINIFIX_CLIENT6=011=53232830114=017=EXEC_177505448482937=GEN_177505448482639=054=255=MSFT150=0151=10010=226)
Persisted Order: 532328301
<20260401-14:41:44, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=6435=049=MINIFIX_CLIENT56=EXEC_SERVER34=552=20260401-14:41:4410=154)
<20260401-14:41:55, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=6835=034=449=EXEC_SERVER52=20260401-14:41:55.50856=MINIFIX_CLIENT10=106)
<20260401-14:42:10, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=13435=D49=MINIFIX_CLIENT56=EXEC_SERVER34=652=20260401-14:42:1011=53232830221=155=MSFT54=160=20260401-14:42:1040=244=5238=15010=239)
ORDER RECEIVED: ID=532328302 Side=BUY Sym=MSFT Px=52.00 Qty=150
TRADE EXECUTED: Sym=MSFT Qty=100 Px=50.00 (resting price)
TRADE EXECUTED: Sym=MSFT Qty=50 Px=51.00 (resting price)
<20260401-14:42:10, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, outgoing> (8=FIX.4.49=16535=834=549=EXEC_SERVER52=20260401-14:42:10.07256=MINIFIX_CLIENT6=011=53232830214=017=EXEC_177505453007137=GEN_177505453000939=054=155=MSFT150=0151=15010=193)
Persisted Order: 532328302
<20260401-14:42:14, FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT, incoming> (8=FIX.4.49=6435=049=MINIFIX_CLIENT56=EXEC_SERVER34=752=20260401-14:42:1410=154)
```

## Week 8

Date: 1st April 2026

1. Submit a screenshot of the MiniFix Blotter showing an order with OrdStatus=Filled and ExecType=Trade.

The screenshot below shows MiniFix blotter entries where:

1. OrdStatus = Filled
2. ExecType = Trade

![MiniFix Blotter Evidence](assets/minifix-blotter.png)

Additional UI evidence for the same execution flow:

![UI Blotter Evidence](assets/ui-blotter.png)

## Week 9

Date: 1st April 2026

### 1. Latency Graph (Average Latency vs Throughput)

Required test points: 100, 500, and 1000 orders/sec.

Primary graph evidence:

![Average Latency vs Throughput](assets/performance_q1_combined.png)

### 2. Screenshots (JVisualVM CPU and Memory)

JVisualVM monitor screenshot during load test:

![JVisualVM CPU and Memory Usage](assets/jvisualvm.png)

### 3. Conclusion (System Bottleneck)

The main bottleneck in this system is the persistence path and logging overhead:

1. Database writes are slower than in-memory matching and message parsing, so DB I/O becomes the throughput limiter during burst load.
2. Heavy console logging during high-frequency runs adds avoidable CPU and I/O overhead, increasing latency jitter.

Therefore, the practical bottleneck is primarily **Database I/O**, with **console logging** as a secondary contributor.

## Week 10

Date: 1st April 2026

### Resilience Log

```
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.SocketAcceptor - SessionTimer started
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketAcceptor - Listening for connections at 0.0.0.0/0.0.0.0:9876 for session(s) [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT]
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Started QFJ Message Processor
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketInitiator - SessionTimer started
[QFJ Message Processor] INFO quickfix.SocketInitiator - Started QFJ Message Processor
[NioProcessor-2] INFO quickfix.mina.acceptor.AcceptorIoHandler - MINA session created: local=/127.0.0.1:9876, class org.apache.mina.transport.socket.nio.NioSocketSession, remote=/127.0.0.1:52141
[main] INFO quickfix.SocketInitiator - Logging out all sessions
[main] INFO quickfix.SocketInitiator - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketInitiator - Stopped QFJ Message Processor
[main] INFO quickfix.SocketAcceptor - Logging out all sessions
[main] INFO quickfix.SocketAcceptor - No longer accepting connections on /[0:0:0:0:0:0:0:0]:9876
[main] INFO quickfix.SocketAcceptor - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Stopped QFJ Message Processor
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.SocketAcceptor - SessionTimer started
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false      
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketAcceptor - Listening for connections at 0.0.0.0/0.0.0.0:9876 for session(s) [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT]
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Started QFJ Message Processor
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false      
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketInitiator - SessionTimer started
[QFJ Message Processor] INFO quickfix.SocketInitiator - Started QFJ Message Processor
[NioProcessor-30] INFO quickfix.mina.acceptor.AcceptorIoHandler - MINA session created: local=/127.0.0.1:9876, class org.apache.mina.transport.socket.nio.NioSocketSession, remote=/127.0.0.1:49471
[main] INFO quickfix.SocketInitiator - Logging out all sessions
[main] INFO quickfix.SocketInitiator - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketInitiator - Stopped QFJ Message Processor
[main] INFO quickfix.SocketAcceptor - Logging out all sessions
[main] INFO quickfix.SocketAcceptor - No longer accepting connections on /[0:0:0:0:0:0:0:0]:9876
[main] INFO quickfix.SocketAcceptor - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Stopped QFJ Message Processor
```

## Week 11

Screenshot of UI showing the "Option Price" updating alongside the "Last Traded Price" ticker

![Black Scholes UI](./assets/black-scholes-ui.png)

## Week 12

Please check the final deliverables in the main README [here](../README.md).