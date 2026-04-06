package com.cm;

import org.java_websocket.server.WebSocketServer;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;

public class OrderBroadcaster extends WebSocketServer {
    private final Gson gson = new Gson();

    public OrderBroadcaster(int port) {
        super(new InetSocketAddress(port));
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("UI Connected: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        // We generally don't expect messages FROM the UI in this lab
    }

    @Override
    public void onStart() {
        System.out.println("WebSocket server started");
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        System.out.println("UI Disconnected: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        System.err.println("Error: " + ex.getMessage());
    }

    public void broadcastOrder(Order order) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "ORDER");
        payload.put("data", order);
        String json = gson.toJson(payload);
        broadcast(json);
    }

    public void broadcastTrade(Execution execution) {
        Map<String, Object> payload = new HashMap<>();
        Map<String, Object> tradeData = new HashMap<>();
        tradeData.put("execId", execution.getExecId());
        tradeData.put("orderId", execution.getOrderId());
        tradeData.put("symbol", execution.getSymbol());
        tradeData.put("side", String.valueOf(execution.getSide()));
        tradeData.put("execQty", execution.getExecQty());
        tradeData.put("execPrice", execution.getExecPrice());
        tradeData.put("matchTime", execution.getMatchTime() == null ? null : execution.getMatchTime().toString());
        payload.put("type", "TRADE");
        payload.put("data", tradeData);
        String json = gson.toJson(payload);
        broadcast(json);
    }

    public void broadcastOptionUpdate(String optionSymbol, double spotPrice, double optionPrice) {
        Map<String, Object> payload = new HashMap<>();
        Map<String, Object> optionData = new HashMap<>();
        optionData.put("optionSymbol", optionSymbol);
        optionData.put("spotPrice", spotPrice);
        optionData.put("price", optionPrice);
        optionData.put("timestamp", java.time.LocalDateTime.now().toString());
        payload.put("type", "OPTION_UPDATE");
        payload.put("data", optionData);
        String json = gson.toJson(payload);
        broadcast(json);
    }
}