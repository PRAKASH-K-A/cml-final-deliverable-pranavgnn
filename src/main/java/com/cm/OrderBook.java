package com.cm;

import java.util.Collections;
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

    public void addToBook(Order order) {
        NavigableMap<Double, List<Order>> side = order.getSide() == '1' ? bids : asks;
        side.computeIfAbsent(order.getPrice(), k -> new LinkedList<>()).add(order);
    }
}
