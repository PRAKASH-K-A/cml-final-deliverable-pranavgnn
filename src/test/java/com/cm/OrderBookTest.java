package com.cm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

public class OrderBookTest {

    @Test
    void buyOrderMatchesLowestAsksAndLeavesRemainderAsBid() {
        OrderBook book = new OrderBook("MSFT");

        Order restingAsk1 = new Order("SELL_A", "MSFT", '2', 50.00, 100);
        Order restingAsk2 = new Order("SELL_B", "MSFT", '2', 51.00, 100);
        book.addToBook(restingAsk1);
        book.addToBook(restingAsk2);

        Order aggressorBuy = new Order("BUY_X", "MSFT", '1', 52.00, 250);
        List<Execution> trades = book.match(aggressorBuy);

        assertEquals(2, trades.size());
        assertEquals(100, trades.get(0).getExecQty());
        assertEquals(50.00, trades.get(0).getExecPrice(), 0.0001);
        assertEquals(100, trades.get(1).getExecQty());
        assertEquals(51.00, trades.get(1).getExecPrice(), 0.0001);

        // Remaining 50 should rest on bid side at aggressor price.
        assertEquals(50.0, aggressorBuy.getQuantity(), 0.0001);
        assertTrue(book.getBids().containsKey(52.00));
        assertEquals(1, book.getBids().get(52.00).size());
        assertEquals(50.0, book.getBids().get(52.00).get(0).getQuantity(), 0.0001);

        // Both ask levels were fully consumed and should be cleaned up.
        assertTrue(book.getAsks().isEmpty());
    }

    @Test
    void sellOrderRespectsTimePriorityAtSamePriceLevel() {
        OrderBook book = new OrderBook("GOOG");

        Order bidFirst = new Order("BUY_FIRST", "GOOG", '1', 100.00, 60);
        Order bidSecond = new Order("BUY_SECOND", "GOOG", '1', 100.00, 80);
        book.addToBook(bidFirst);
        book.addToBook(bidSecond);

        Order aggressorSell = new Order("SELL_X", "GOOG", '2', 100.00, 100);
        List<Execution> trades = book.match(aggressorSell);

        assertEquals(2, trades.size());

        // FIFO at same price: first resting order should be consumed first.
        assertEquals(60, trades.get(0).getExecQty());
        assertEquals(100.00, trades.get(0).getExecPrice(), 0.0001);

        assertEquals(40, trades.get(1).getExecQty());
        assertEquals(100.00, trades.get(1).getExecPrice(), 0.0001);

        assertFalse(book.getBids().isEmpty());
        assertEquals(1, book.getBids().get(100.00).size());
        assertEquals(40.0, book.getBids().get(100.00).get(0).getQuantity(), 0.0001);
    }

    @Test
    void noMatchWhenSpreadDoesNotCross() {
        OrderBook book = new OrderBook("IBM");

        book.addToBook(new Order("SELL_ONLY", "IBM", '2', 101.00, 100));
        Order incomingBuy = new Order("BUY_LOW", "IBM", '1', 100.00, 100);

        List<Execution> trades = book.match(incomingBuy);

        assertTrue(trades.isEmpty());
        assertTrue(book.getBids().containsKey(100.00));
        assertTrue(book.getAsks().containsKey(101.00));
    }
}
