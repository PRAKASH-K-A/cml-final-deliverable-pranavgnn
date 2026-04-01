import csv
import os
import matplotlib.pyplot as plt


def load_latency_csv(csv_path):
    batches = []
    avg = []
    min_vals = []
    max_vals = []

    with open(csv_path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            batches.append(int(row["batch"]))
            avg.append(float(row["avg_latency_us"]))
            min_vals.append(float(row["min_latency_us"]))
            max_vals.append(float(row["max_latency_us"]))

    return batches, avg, min_vals, max_vals


def load_throughput_csv(csv_path):
    batches = []
    throughput = []

    with open(csv_path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            batches.append(int(row["batch"]))
            throughput.append(float(row["throughput_orders_per_sec"]))

    return batches, throughput


def plot_latency(batches, avg, min_vals, max_vals, output_path):
    plt.figure(figsize=(10, 6))
    plt.plot(batches, avg, marker="o", linewidth=2.2, label="Average Latency")
    plt.plot(batches, min_vals, marker="s", linestyle="--", linewidth=1.8, label="Min Latency")
    plt.plot(batches, max_vals, marker="^", linestyle="--", linewidth=1.8, label="Max Latency")

    plt.title("Tick-to-Trade Latency Trend (Q1)")
    plt.xlabel("Batch Number (1000 orders per batch)")
    plt.ylabel("Latency (microseconds)")
    plt.xticks(batches)
    plt.grid(True, alpha=0.3)
    plt.legend()
    plt.tight_layout()
    plt.savefig(output_path, dpi=200)
    plt.close()


def plot_throughput(batches, throughput, output_path):
    plt.figure(figsize=(10, 6))
    plt.plot(batches, throughput, marker="o", linewidth=2.2, color="#d35400", label="Throughput")
    plt.title("Throughput Trend")
    plt.xlabel("Batch Number (1000 orders per batch)")
    plt.ylabel("Throughput (orders/second)")
    plt.xticks(batches)
    plt.grid(True, alpha=0.3)
    plt.legend()
    plt.tight_layout()
    plt.savefig(output_path, dpi=200)
    plt.close()


def plot_combined(batches_latency, avg, min_vals, max_vals, batches_tp, throughput, output_path):
    fig, axes = plt.subplots(2, 1, figsize=(10, 10), sharex=False)

    axes[0].plot(batches_latency, avg, marker="o", linewidth=2.0, label="Average Latency")
    axes[0].plot(batches_latency, min_vals, marker="s", linestyle="--", linewidth=1.6, label="Min Latency")
    axes[0].plot(batches_latency, max_vals, marker="^", linestyle="--", linewidth=1.6, label="Max Latency")
    axes[0].set_title("Tick-to-Trade Latency Trend")
    axes[0].set_xlabel("Batch Number (1000 orders per batch)")
    axes[0].set_ylabel("Latency (microseconds)")
    axes[0].set_xticks(batches_latency)
    axes[0].grid(True, alpha=0.3)
    axes[0].legend()

    axes[1].plot(batches_tp, throughput, marker="o", linewidth=2.0, color="#d35400", label="Throughput")
    axes[1].set_title("Throughput Trend")
    axes[1].set_xlabel("Batch Number (1000 orders per batch)")
    axes[1].set_ylabel("Orders per second")
    axes[1].set_xticks(batches_tp)
    axes[1].grid(True, alpha=0.3)
    axes[1].legend()

    fig.tight_layout()
    fig.savefig(output_path, dpi=220)
    plt.close(fig)


def main():
    base_dir = os.path.dirname(os.path.abspath(__file__))
    latency_csv_path = os.path.join(base_dir, "latency_data.csv")
    throughput_csv_path = os.path.join(base_dir, "throughput_data.csv")
    latency_output_path = os.path.join(base_dir, "latency_q1_plot.png")
    throughput_output_path = os.path.join(base_dir, "throughput_q1_plot.png")
    combined_output_path = os.path.join(base_dir, "performance_q1_combined.png")

    if not os.path.exists(latency_csv_path):
        raise FileNotFoundError(f"Missing latency CSV: {latency_csv_path}")
    if not os.path.exists(throughput_csv_path):
        raise FileNotFoundError(
            f"Missing throughput CSV: {throughput_csv_path}. Run stress test once to generate it.")

    batches_latency, avg, min_vals, max_vals = load_latency_csv(latency_csv_path)
    batches_tp, throughput = load_throughput_csv(throughput_csv_path)

    plot_latency(batches_latency, avg, min_vals, max_vals, latency_output_path)
    plot_throughput(batches_tp, throughput, throughput_output_path)
    plot_combined(batches_latency, avg, min_vals, max_vals, batches_tp, throughput, combined_output_path)

    print(f"Latency plot created: {latency_output_path}")
    print(f"Throughput plot created: {throughput_output_path}")
    print(f"Combined plot created: {combined_output_path}")


if __name__ == "__main__":
    main()
