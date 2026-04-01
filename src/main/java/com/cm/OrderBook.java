package com.cm;

import java.util.Collections;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.NavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;

public class OrderBook {
    private final String symbol;

    // Bids are stored from high to low price.
    private final NavigableMap<Double, List<Order>> bids = new ConcurrentSkipListMap<>(Collections.reverseOrder());

    // Asks are stored from low to high price.
    private final NavigableMap<Double, List<Order>> asks = new ConcurrentSkipListMap<>();

    public OrderBook(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public NavigableMap<Double, List<Order>> getBids() {
        return bids;
    }

    public NavigableMap<Double, List<Order>> getAsks() {
        return asks;
    }

    public synchronized List<Execution> match(Order incoming) {
        List<Execution> executions = new ArrayList<>();

        if (incoming.getSide() == '1') {
            matchOrder(incoming, asks, executions);
        } else {
            matchOrder(incoming, bids, executions);
        }

        if (incoming.getQuantity() > 0) {
            addToBook(incoming);
        }

        return executions;
    }

    public void addToBook(Order order) {
        NavigableMap<Double, List<Order>> side = order.getSide() == '1' ? bids : asks;
        side.computeIfAbsent(order.getPrice(), k -> new LinkedList<>()).add(order);
    }

    private void matchOrder(Order incoming, NavigableMap<Double, List<Order>> oppositeSide, List<Execution> trades) {
        while (incoming.getQuantity() > 0 && !oppositeSide.isEmpty()) {
            double bestPrice = oppositeSide.firstKey();
            boolean isBuy = incoming.getSide() == '1';

            // Buy cannot cross ask above its limit, and sell cannot cross bid below its
            // limit.
            if (isBuy && incoming.getPrice() < bestPrice) {
                break;
            }
            if (!isBuy && incoming.getPrice() > bestPrice) {
                break;
            }

            List<Order> ordersAtLevel = oppositeSide.get(bestPrice);
            Order resting = ordersAtLevel.get(0);

            double tradeQty = Math.min(incoming.getQuantity(), resting.getQuantity());
            Execution execution = new Execution(
                    "EXEC_" + System.nanoTime(),
                    incoming.getOrderId(),
                    incoming.getSymbol(),
                    incoming.getSide(),
                    (int) tradeQty,
                    bestPrice,
                    java.time.LocalDateTime.now());
            trades.add(execution);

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
}
