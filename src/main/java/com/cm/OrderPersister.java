package com.cm;

import java.util.concurrent.BlockingQueue;

public class OrderPersister implements Runnable {
    private final BlockingQueue<Object> queue;
    private volatile boolean running = true;

    public OrderPersister(BlockingQueue<Object> queue) {
        this.queue = queue;
    }

    @Override
    public void run() {
        System.out.println("Persistence Worker Started...");
        while (running) {
            try {
                // take() blocks until an item is available
                Object item = queue.take();
                if (item instanceof Order) {
                    Order order = (Order) item;
                    boolean persisted = DatabaseManager.insertOrder(order);
                    if (persisted) {
                        System.out.println("Persisted Order: " + order.getClOrdID());
                    } else {
                        System.err.println("Failed to persist order: " + order.getClOrdID());
                    }
                } else if (item instanceof Execution) {
                    Execution execution = (Execution) item;
                    boolean persisted = DatabaseManager.insertExecution(execution);
                    if (persisted) {
                        System.out.println("Persisted Execution: " + execution.getExecId());
                    } else {
                        System.err.println("Failed to persist execution: " + execution.getExecId());
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void stop() {
        this.running = false;
    }
}