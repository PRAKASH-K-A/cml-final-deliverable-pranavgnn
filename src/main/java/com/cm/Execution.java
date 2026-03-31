package com.cm;

import java.time.LocalDateTime;

public class Execution {
    private String execId;
    private String orderId;
    private String symbol;
    private char side;
    private int execQty;
    private double execPrice;
    private LocalDateTime matchTime;

    public Execution() {
    }

    public Execution(String execId, String orderId, String symbol, char side, int execQty, double execPrice,
            LocalDateTime matchTime) {
        this.execId = execId;
        this.orderId = orderId;
        this.symbol = symbol;
        this.side = side;
        this.execQty = execQty;
        this.execPrice = execPrice;
        this.matchTime = matchTime;
    }

    public String getExecId() {
        return execId;
    }

    public void setExecId(String execId) {
        this.execId = execId;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public char getSide() {
        return side;
    }

    public void setSide(char side) {
        this.side = side;
    }

    public int getExecQty() {
        return execQty;
    }

    public void setExecQty(int execQty) {
        this.execQty = execQty;
    }

    public double getExecPrice() {
        return execPrice;
    }

    public void setExecPrice(double execPrice) {
        this.execPrice = execPrice;
    }

    public LocalDateTime getMatchTime() {
        return matchTime;
    }

    public void setMatchTime(LocalDateTime matchTime) {
        this.matchTime = matchTime;
    }
}
