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
