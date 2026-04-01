# CM Lab 7 - Writeup

Date: 1st April 2026

## 1. Code: `matchOrder` logic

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

## 2. Trace: Price-Time priority proof

Input:

1. Sell 100 @ 50.00 (Resting A)
2. Sell 100 @ 51.00 (Resting B)
3. Buy 150 @ 52.00 (Aggressive)

Output trace:

1. Trade 1: 100 @ 50.00 (matches Resting A first)
2. Trade 2: 50 @ 51.00 (matches Resting B next)
3. Remaining Buy: 0

Additional trace (to show remaining buy on book):

1. Sell 100 @ 50.00
2. Sell 100 @ 51.00
3. Buy 250 @ 52.00
4. Trade 1: 100 @ 50.00
5. Trade 2: 100 @ 51.00
6. Remaining Buy added to book: 50 @ 52.00
