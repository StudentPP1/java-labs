package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PerformanceBenchmarkMain {
    private static final int WARMUP_REQUESTS = 1_000;
    private static final int BENCHMARK_REQUESTS = 10_000;

    private static final long NANOS_IN_MILLISECOND = 1_000_000L;
    private static final double NANOS_IN_SECOND = 1_000_000_000.0;
    private static final long BYTES_IN_MEGABYTE = 1024L * 1024L;

    private static final ThreadMXBean THREAD_MX_BEAN = ManagementFactory.getThreadMXBean();

    private record BenchmarkResult(
            double totalTimeSeconds,
            double throughputOpsPerSecond,
            long latencyP50Ms,
            long latencyP95Ms,
            long latencyP99Ms,
            int peakThreadCount,
            long usedHeapMb
    ) {}

    static void main(String[] args) {
        List<TravelProvider> providers = List.of(
                new TravelProvider("SkyScanner"),
                new TravelProvider("Booking"),
                new TravelProvider("Expedia")
        );

        SearchQuery query = new SearchQuery(
                "KBP",
                "LHR",
                LocalDate.now().plusDays(7)
        );

        System.out.printf("Benchmark: %d warm-up requests, %d measured requests, %d providers%n%n",
                WARMUP_REQUESTS, BENCHMARK_REQUESTS, providers.size());

        try (AbstractAggregator platformThreadAggregator = new PlatformThreadAggregator(providers)) {
            runBenchmark("ThreadPool (10 platform threads)", platformThreadAggregator, query);
        }
        try (AbstractAggregator virtualThreadAggregator = new VirtualThreadAggregator(providers)) {
            runBenchmark("Virtual Threads", virtualThreadAggregator, query);
        }
        try (AbstractAggregator asyncAggregator = new AsyncAggregator(providers)) {
            runBenchmark("CompletableFuture (common pool)", asyncAggregator, query);
        }
    }

    private static void runBenchmark(String approachName, FlightHotelAggregator aggregator, SearchQuery query) {
        warmUpJit(aggregator, query);
        resetMemoryAndPeakThreadCount();
        BenchmarkResult result = measureExecutionPhase(aggregator, query);
        printResult(approachName, result);
    }

    private static void warmUpJit(FlightHotelAggregator aggregator, SearchQuery query) {
        sendRequestsInParallelAndGetLatenciesMs(aggregator, query, WARMUP_REQUESTS);
    }

    private static void resetMemoryAndPeakThreadCount() {
        System.gc();
        THREAD_MX_BEAN.resetPeakThreadCount();
    }

    private static BenchmarkResult measureExecutionPhase(FlightHotelAggregator aggregator, SearchQuery query) {
        long startTimeNanos = System.nanoTime();
        long[] requestLatenciesMs = sendRequestsInParallelAndGetLatenciesMs(aggregator, query, BENCHMARK_REQUESTS);
        long totalTimeNanos = System.nanoTime() - startTimeNanos;

        long usedHeapMb = getUsedHeapMb();
        int peakThreadCount = THREAD_MX_BEAN.getPeakThreadCount();

        double totalTimeSeconds = totalTimeNanos / NANOS_IN_SECOND;
        double throughputOpsPerSecond = BENCHMARK_REQUESTS / totalTimeSeconds;

        Arrays.sort(requestLatenciesMs);

        return new BenchmarkResult(
                totalTimeSeconds,
                throughputOpsPerSecond,
                getPercentileFromSorted(requestLatenciesMs, 50),
                getPercentileFromSorted(requestLatenciesMs, 95),
                getPercentileFromSorted(requestLatenciesMs, 99),
                peakThreadCount,
                usedHeapMb
        );
    }

    private static long[] sendRequestsInParallelAndGetLatenciesMs(FlightHotelAggregator aggregator,
                                                                  SearchQuery query,
                                                                  int requestCount) {
        long[] requestLatenciesMs = new long[requestCount];

        try (ExecutorService loadGenerator = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int requestIndex = 0; requestIndex < requestCount; requestIndex++) {
                int currentRequestIndex = requestIndex;
                loadGenerator.submit(() -> {
                    long requestStartNanos = System.nanoTime();
                    aggregator.aggregateOffers(query);
                    long requestDurationNanos = System.nanoTime() - requestStartNanos;
                    requestLatenciesMs[currentRequestIndex] = requestDurationNanos / NANOS_IN_MILLISECOND;
                });
            }
        }

        return requestLatenciesMs;
    }

    private static long getUsedHeapMb() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / BYTES_IN_MEGABYTE;
    }

    private static long getPercentileFromSorted(long[] sortedValues, double percent) {
        int index = (int) Math.ceil(percent / 100.0 * sortedValues.length) - 1;
        return sortedValues[Math.max(0, index)];
    }

    private static void printResult(String approachName, BenchmarkResult result) {
        System.out.println("Name: " + approachName);
        System.out.printf("Total time:          %.2f s%n", result.totalTimeSeconds());
        System.out.printf("Throughput:          %.2f ops/sec%n", result.throughputOpsPerSecond());
        System.out.printf("Latency p50:         %d ms%n", result.latencyP50Ms());
        System.out.printf("Latency p95:         %d ms%n", result.latencyP95Ms());
        System.out.printf("Latency p99:         %d ms%n", result.latencyP99Ms());
        System.out.printf("Peak thread count:   %d%n", result.peakThreadCount());
        System.out.printf("Heap usage:          %d MB%n%n", result.usedHeapMb());
    }
}
