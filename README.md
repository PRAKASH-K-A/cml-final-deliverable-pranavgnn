# CM Lab Final Submission

## Submitted by

Pranav G Nayak <br>
Fintech A10 <br>
230958011

Date: 7th April 2026

## Source Code

Requested source code is in this repository. Repository structure for the requested code:

```
- src -> Java Backend
- frontend/src -> React Frontend
```

## Configuration

order-service.cfg file can be found [here](./order-service.cfg).

Alternatively, here's the contents:

```cfg
[DEFAULT]
ConnectionType=acceptor
StartTime=00:00:00
EndTime=00:00:00
HeartBtInt=30
SenderCompID=EXEC_SERVER
TargetCompID=MINIFIX_CLIENT
UseDataDictionary=Y
DataDictionary=FIX44.xml
UseLocalTime=Y
FileStorePath=target/data/ordermatch

[SESSION]
BeginString=FIX.4.4
SocketAcceptPort=9876
ResetOnLogon=N
ResetOnLogout=N
ResetOnDisconnect=N
```

## Database Dump

The lab project's database schema is present in an SQL file [here](./writeup/trading_system_schema.sql).

Alternatively, here's the contents:

```sql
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
```

## Lab Report

Entire lab's complete writeup can be found [here](./writeup/README.md).