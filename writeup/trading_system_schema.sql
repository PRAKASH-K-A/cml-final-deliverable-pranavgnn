CREATE DATABASE IF NOT EXISTS order_db;
USE order_db;

CREATE TABLE IF NOT EXISTS orders (
    order_id VARCHAR(50) PRIMARY KEY,
    cl_ord_id VARCHAR(50),
    symbol VARCHAR(20),
    side CHAR(1),
    price DECIMAL(15, 2),
    quantity DECIMAL(15, 2),
    status VARCHAR(20),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS security_master (
    symbol VARCHAR(20) PRIMARY KEY,
    security_type VARCHAR(20),
    description VARCHAR(100),
    underlying VARCHAR(20),
    lot_size INT DEFAULT 100
);

CREATE TABLE IF NOT EXISTS customer_master (
    customer_code VARCHAR(20) PRIMARY KEY,
    customer_name VARCHAR(100),
    customer_type VARCHAR(20),
    credit_limit DECIMAL(20, 2)
);

CREATE TABLE IF NOT EXISTS executions (
    exec_id VARCHAR(50) PRIMARY KEY,
    order_id VARCHAR(50),
    symbol VARCHAR(20),
    side CHAR(1),
    exec_qty INT,
    exec_price DECIMAL(15, 2),
    match_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order FOREIGN KEY (order_id) REFERENCES orders(order_id)
);

INSERT IGNORE INTO security_master (symbol, security_type, description, lot_size) VALUES
('GOOG', 'CS', 'Alphabet Inc.', 1),
('MSFT', 'CS', 'Microsoft Corp.', 1),
('IBM', 'CS', 'IBM Corp.', 1);

INSERT IGNORE INTO customer_master (customer_code, customer_name, customer_type, credit_limit) VALUES
('CLIENT_A', 'Retail Test Client', 'RETAIL', 1000000.00),
('CLIENT_B', 'Institutional Test Client', 'INSTITUTIONAL', 5000000.00);