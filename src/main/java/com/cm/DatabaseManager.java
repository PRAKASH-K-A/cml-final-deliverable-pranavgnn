package com.cm;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

public class DatabaseManager {
    private static final int DB_INIT_MAX_RETRIES = 12;
    private static final int DB_OPERATION_MAX_RETRIES = 5;
    private static final long DB_INIT_RETRY_DELAY_MS = 1500L;
    private static final long DB_OPERATION_RETRY_DELAY_MS = 1000L;
    private static final String HOST = System.getenv().getOrDefault("DB_HOST", "localhost");
    private static final String PORT = System.getenv().getOrDefault("DB_PORT", "3306");
    private static final String DB_NAME = System.getenv().getOrDefault("DB_NAME", "order_db");
    private static final String USER = System.getenv().getOrDefault("DB_USER", "root");
    private static final String PASS = System.getenv().getOrDefault("DB_PASS", "root");
    private static final String BASE_URL = String.format("jdbc:mysql://%s:%s", HOST, PORT);
    private static final String JDBC_OPTIONS = "?connectTimeout=5000&socketTimeout=10000&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC";
    private static final String URL = BASE_URL + "/" + DB_NAME + JDBC_OPTIONS;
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

    private static final String CREATE_SECURITY_MASTER_TABLE = "CREATE TABLE IF NOT EXISTS security_master ("
            + "symbol VARCHAR(20) PRIMARY KEY, "
            + "security_type VARCHAR(20), "
            + "description VARCHAR(100), "
            + "underlying VARCHAR(20), "
            + "lot_size INT DEFAULT 100"
            + ")";

    private static final String CREATE_CUSTOMER_MASTER_TABLE = "CREATE TABLE IF NOT EXISTS customer_master ("
            + "customer_code VARCHAR(20) PRIMARY KEY, "
            + "customer_name VARCHAR(100), "
            + "customer_type VARCHAR(20), "
            + "credit_limit DECIMAL(20, 2)"
            + ")";

    private static final String CREATE_EXECUTIONS_TABLE = "CREATE TABLE IF NOT EXISTS executions ("
            + "exec_id VARCHAR(50) PRIMARY KEY, "
            + "order_id VARCHAR(50), "
            + "symbol VARCHAR(20), "
            + "side CHAR(1), "
            + "exec_qty INT, "
            + "exec_price DECIMAL(15, 2), "
            + "match_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
            + "CONSTRAINT fk_order FOREIGN KEY (order_id) REFERENCES orders(order_id)"
            + ")";

    public static boolean insertOrder(Order order) {
        String sql = "INSERT INTO orders (order_id, cl_ord_id, symbol, side, price, quantity, status) VALUES (?, ?, ?, ?, ?, ?, ?)";

        if (!initializeDatabase()) {
            return false;
        }

        for (int attempt = 1; attempt <= DB_OPERATION_MAX_RETRIES; attempt++) {
            try (Connection conn = getConnectionWithRetry("insertOrder", attempt);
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
                if (attempt == DB_OPERATION_MAX_RETRIES) {
                    System.err.println("insertOrder failed after retries.");
                    e.printStackTrace();
                    return false;
                }
                sleepOperationRetry(attempt, e, "insertOrder");
            }
        }

        return false;
    }

    public static boolean insertExecution(Execution execution) {
        String sql = "INSERT INTO executions (exec_id, order_id, symbol, side, exec_qty, exec_price, match_time) VALUES (?, ?, ?, ?, ?, ?, ?)";

        if (!initializeDatabase()) {
            return false;
        }

        for (int attempt = 1; attempt <= DB_OPERATION_MAX_RETRIES; attempt++) {
            try (Connection conn = getConnectionWithRetry("insertExecution", attempt);
                    PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, execution.getExecId());
                pstmt.setString(2, execution.getOrderId());
                pstmt.setString(3, execution.getSymbol());
                pstmt.setString(4, String.valueOf(execution.getSide()));
                pstmt.setInt(5, execution.getExecQty());
                pstmt.setDouble(6, execution.getExecPrice());
                pstmt.setTimestamp(7, java.sql.Timestamp.valueOf(execution.getMatchTime()));
                pstmt.executeUpdate();
                return true;
            } catch (SQLException e) {
                if (attempt == DB_OPERATION_MAX_RETRIES) {
                    System.err.println("insertExecution failed after retries.");
                    e.printStackTrace();
                    return false;
                }
                sleepOperationRetry(attempt, e, "insertExecution");
            }
        }

        return false;
    }

    public static Map<String, Security> loadSecurityMaster() {
        Map<String, Security> securities = new HashMap<>();
        if (!initializeDatabase()) {
            return securities;
        }

        String sql = "SELECT symbol, security_type, description, underlying, lot_size FROM security_master";
        for (int attempt = 1; attempt <= DB_OPERATION_MAX_RETRIES; attempt++) {
            try (Connection conn = getConnectionWithRetry("loadSecurityMaster", attempt);
                    Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    Security security = new Security(
                            rs.getString("symbol"),
                            rs.getString("security_type"),
                            rs.getString("description"),
                            rs.getString("underlying"),
                            rs.getInt("lot_size"));
                    securities.put(security.getSymbol(), security);
                }
                return securities;
            } catch (SQLException e) {
                if (attempt == DB_OPERATION_MAX_RETRIES) {
                    System.err.println("loadSecurityMaster failed after retries.");
                    e.printStackTrace();
                    return securities;
                }
                sleepOperationRetry(attempt, e, "loadSecurityMaster");
            }
        }

        return securities;
    }

    private static Connection getConnectionWithRetry(String operation, int attempt) throws SQLException {
        try {
            return DriverManager.getConnection(URL, USER, PASS);
        } catch (SQLException e) {
            System.err.printf("DB connection issue during %s (attempt %d/%d): %s%n",
                    operation, attempt, DB_OPERATION_MAX_RETRIES, e.getMessage());
            throw e;
        }
    }

    private static synchronized boolean initializeDatabase() {
        if (initialized) {
            return true;
        }

        String createDatabase = "CREATE DATABASE IF NOT EXISTS " + DB_NAME;
        for (int attempt = 1; attempt <= DB_INIT_MAX_RETRIES; attempt++) {
            try (Connection baseConn = DriverManager.getConnection(BASE_URL + "/" + JDBC_OPTIONS, USER, PASS);
                    Statement stmt = baseConn.createStatement()) {
                stmt.executeUpdate(createDatabase);
            } catch (SQLException e) {
                if (attempt == DB_INIT_MAX_RETRIES) {
                    System.err.println("Database initialization failed while creating DB after retries.");
                    e.printStackTrace();
                    return false;
                }
                sleepBeforeRetry(attempt, e);
                continue;
            }

            try (Connection dbConn = DriverManager.getConnection(URL, USER, PASS);
                    Statement stmt = dbConn.createStatement()) {
                stmt.executeUpdate(CREATE_ORDERS_TABLE);
                stmt.executeUpdate(CREATE_SECURITY_MASTER_TABLE);
                stmt.executeUpdate(CREATE_CUSTOMER_MASTER_TABLE);
                stmt.executeUpdate(CREATE_EXECUTIONS_TABLE);
                // Ensure existing environments converge to the expected schema.
                stmt.executeUpdate("ALTER TABLE orders MODIFY COLUMN price DECIMAL(15, 2)");
                stmt.executeUpdate("ALTER TABLE orders MODIFY COLUMN quantity DECIMAL(15, 2)");
                stmt.executeUpdate("ALTER TABLE orders MODIFY COLUMN status VARCHAR(20)");
                stmt.executeUpdate(
                        "INSERT IGNORE INTO security_master (symbol, security_type, description, lot_size) VALUES ('GOOG', 'CS', 'Alphabet Inc.', 1)");
                stmt.executeUpdate(
                        "INSERT IGNORE INTO security_master (symbol, security_type, description, lot_size) VALUES ('MSFT', 'CS', 'Microsoft Corp.', 1)");
                stmt.executeUpdate(
                        "INSERT IGNORE INTO security_master (symbol, security_type, description, lot_size) VALUES ('IBM', 'CS', 'IBM Corp.', 1)");
                stmt.executeUpdate(
                        "INSERT IGNORE INTO customer_master (customer_code, customer_name, customer_type, credit_limit) VALUES ('CLIENT_A', 'Retail Test Client', 'RETAIL', 1000000.00)");
                stmt.executeUpdate(
                        "INSERT IGNORE INTO customer_master (customer_code, customer_name, customer_type, credit_limit) VALUES ('CLIENT_B', 'Institutional Test Client', 'INSTITUTIONAL', 5000000.00)");
                initialized = true;
                return true;
            } catch (SQLException e) {
                if (attempt == DB_INIT_MAX_RETRIES) {
                    System.err.println("Database initialization failed while preparing schema after retries.");
                    e.printStackTrace();
                    return false;
                }
                sleepBeforeRetry(attempt, e);
            }
        }

        return false;
    }

    private static void sleepBeforeRetry(int attempt, SQLException e) {
        System.err.printf("Database not ready (attempt %d/%d): %s%n", attempt, DB_INIT_MAX_RETRIES,
                e.getMessage());
        try {
            Thread.sleep(DB_INIT_RETRY_DELAY_MS);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static void sleepOperationRetry(int attempt, SQLException e, String operation) {
        long backoffMs = DB_OPERATION_RETRY_DELAY_MS * (long) Math.min(attempt, 5);
        System.err.printf("Retrying %s (attempt %d/%d) in %dms due to: %s%n",
                operation, attempt, DB_OPERATION_MAX_RETRIES, backoffMs, e.getMessage());
        try {
            Thread.sleep(backoffMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}