# CM Lab 5 - Writeup

Date: 31st March 2026

## 1. Code Snippet: The OrderPersister run loop

Below is the code snippet for the `OrderPersister` run loop, which implements an asynchronous worker that takes orders from the queue and inserts them into the MySQL database.

```java
    @Override
    public void run() {
        System.out.println("Persistence Worker Started...");
        while (running) {
            try {
                // take() blocks until an item is available
                Order order = queue.take();
                DatabaseManager.insertOrder(order);
                System.out.println("Persisted Order: " + order.getClOrdID());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
```

## 2. Screenshot: Result of the SQL query showing populated data

![SQL Query Result](./assets/sql-result.png)

## 3. Analysis

### Why did we use LinkedBlockingQueue?
We used `LinkedBlockingQueue` to decouple the high-throughput order ingestion engine from the relatively slow database insertion operations. Because it operates asynchronously in memory, the main FIX message loop does not have to wait for the slow disk-based database I/O to complete. The `LinkedBlockingQueue` grows dynamically allowing the system to handle temporary bursts in incoming traffic without choking or rejecting orders due to database latency constraints. 

### What would happen if we used a queue with a fixed capacity (e.g., ArrayBlockingQueue) and the database went offline while orders kept coming?
If we used a tightly bounded queue like `ArrayBlockingQueue` with a fixed capacity and the database went offline (or slowed down significantly), the backend worker thread would stop pulling elements from the queue. Due to the high influx of trading orders, the queue would quickly fill up to its limit. 

Once the queue is full, the `.offer(...)` operation in the main latency-sensitive path either gets blocked, taking the entire Order Parsing and Acknowledgement pipeline offline, or fails to enqueue new items—leading to dropped or rejected orders during the outage and potentially crashing the trade engine due to backpressure. `LinkedBlockingQueue` offers more elasticity during temporary database slowdowns.

