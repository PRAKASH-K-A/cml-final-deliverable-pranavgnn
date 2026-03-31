package com.cm;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Order {
    private String orderId;
    private String clOrdID;
    private String symbol;
    private char side;
    private double price;
    private double quantity;
    private String status;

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
}