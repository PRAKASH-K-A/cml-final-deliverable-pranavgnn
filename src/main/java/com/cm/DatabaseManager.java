package com.cm;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String HOST = System.getenv().getOrDefault("DB_HOST", "localhost");
    private static final String PORT = System.getenv().getOrDefault("DB_PORT", "3306");
    private static final String DB_NAME = System.getenv().getOrDefault("DB_NAME", "order_db");
    private static final String USER = System.getenv().getOrDefault("DB_USER", "root");
    private static final String PASS = System.getenv().getOrDefault("DB_PASS", "root");
    private static final String BASE_URL = String.format("jdbc:mysql://%s:%s", HOST, PORT);
    private static final String URL = BASE_URL + "/" + DB_NAME;
    private static volatile boolean initialized = false;

    private static final String CREATE_ORDERS_TABLE = "CREATE TABLE IF NOT EXISTS orders ("
            + "order_id VARCHAR(50) PRIMARY KEY, "
            + "cl_ord_id VARCHAR(50), "
            + "symbol VARCHAR(20), "
            + "side CHAR(1), "
            + "price DECIMAL(15, 2), "
            + "quantity DECIMAL(15, 2), "
            + "status VARCHAR(20), "
            + "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
            + ")";

    public static boolean insertOrder(Order order) {
        String sql = "INSERT INTO orders (order_id, cl_ord_id, symbol, side, price, quantity, status) VALUES (?, ?, ?, ?, ?, ?, ?)";

        if (!initializeDatabase()) {
            return false;
        }

        try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, order.getOrderId());
            pstmt.setString(2, order.getClOrdID());
            pstmt.setString(3, order.getSymbol());
            pstmt.setString(4, String.valueOf(order.getSide()));
            pstmt.setDouble(5, order.getPrice());
            pstmt.setDouble(6, order.getQuantity());
            pstmt.setString(7, order.getStatus());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static synchronized boolean initializeDatabase() {
        if (initialized) {
            return true;
        }

        String createDatabase = "CREATE DATABASE IF NOT EXISTS " + DB_NAME;
        try (Connection baseConn = DriverManager.getConnection(BASE_URL + "/", USER, PASS);
                Statement stmt = baseConn.createStatement()) {
            stmt.executeUpdate(createDatabase);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

        try (Connection dbConn = DriverManager.getConnection(URL, USER, PASS);
                Statement stmt = dbConn.createStatement()) {
            stmt.executeUpdate(CREATE_ORDERS_TABLE);
            // Ensure existing environments converge to the expected schema.
            stmt.executeUpdate("ALTER TABLE orders MODIFY COLUMN price DECIMAL(15, 2)");
            stmt.executeUpdate("ALTER TABLE orders MODIFY COLUMN quantity DECIMAL(15, 2)");
            stmt.executeUpdate("ALTER TABLE orders MODIFY COLUMN status VARCHAR(20)");
            initialized = true;
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}