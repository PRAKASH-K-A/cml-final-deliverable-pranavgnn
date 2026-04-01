# CM Lab 9 - Writeup

Date: 1st April 2026

## 1. Latency Graph (Average Latency vs Throughput)

Required test points: 100, 500, and 1000 orders/sec.

Primary graph evidence:

![Average Latency vs Throughput](performance_q1_combined.png)

## 2. Screenshots (JVisualVM CPU and Memory)

JVisualVM monitor screenshot during load test:

![JVisualVM CPU and Memory Usage](jvisualvm.png)

## 3. Conclusion (System Bottleneck)

The main bottleneck in this system is the persistence path and logging overhead:

1. Database writes are slower than in-memory matching and message parsing, so DB I/O becomes the throughput limiter during burst load.
2. Heavy console logging during high-frequency runs adds avoidable CPU and I/O overhead, increasing latency jitter.

Therefore, the practical bottleneck is primarily **Database I/O**, with **console logging** as a secondary contributor.
