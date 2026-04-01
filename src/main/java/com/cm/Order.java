package com.cm;

public class Order {
    private String orderId;
    private String clOrdID;
    private String symbol;
    private char side;
    private double price;
    private double quantity;
    private String status;

    public Order() {
    }

    public Order(String orderId, String clOrdID, String symbol, char side, double price, double quantity,
            String status) {
        this.orderId = orderId;
        this.clOrdID = clOrdID;
        this.symbol = symbol;
        this.side = side;
        this.price = price;
        this.quantity = quantity;
        this.status = status;
    }

    // Constructor without orderId and status (for creating new orders)
    public Order(String clOrdID, String symbol, char side, double price, double quantity) {
        this.clOrdID = clOrdID;
        this.symbol = symbol;
        this.side = side;
        this.price = price;
        this.quantity = quantity;
        this.orderId = "GEN_" + System.currentTimeMillis();
        this.status = "NEW";
    }

    public String getOrderId() {
        return orderId;
    }

    public String getClOrdID() {
        return clOrdID;
    }

    public String getSymbol() {
        return symbol;
    }

    public char getSide() {
        return side;
    }

    public double getPrice() {
        return price;
    }

    public double getQuantity() {
        return quantity;
    }

    public String getStatus() {
        return status;
    }

    public void reduceQty(double tradeQty) {
        if (tradeQty <= 0) {
            return;
        }
        quantity = Math.max(0, quantity - tradeQty);
        if (quantity == 0) {
            status = "FILLED";
        } else {
            status = "PARTIALLY_FILLED";
        }
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public void setClOrdID(String clOrdID) {
        this.clOrdID = clOrdID;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public void setSide(char side) {
        this.side = side;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}