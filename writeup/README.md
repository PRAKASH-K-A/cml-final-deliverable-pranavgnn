# CM Lab 6 - Writeup

Date: 31st March 2026

## 1. ER Diagram: Orders, Executions, Security Master, Customer Master

![ER Diagram](./assets/erd.png)

## 2. Java Snippet: Preloading Security Master into memory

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

## 3. SQL: Executions table creation script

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
