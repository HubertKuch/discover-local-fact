import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

/** Usage: java ApiLoad.java BASE_URL CLIENTS WARMUP_SECONDS SECONDS. Every fourth request asks for Warsaw. */
class ApiLoad {

    public static void main(String[] args) throws Exception {
        int clients = Integer.parseInt(args[1]);
        run(args[0], clients, Integer.parseInt(args[2]));
        int seconds = Integer.parseInt(args[3]);
        var times = run(args[0], clients, seconds);
        System.out.printf(Locale.ROOT, "%d requests, %.0f/s, p50 %.1f ms, p95 %.1f ms, p99 %.1f ms%n",
                times.length, (double) times.length / seconds,
                at(times, .5), at(times, .95), at(times, .99));
    }

    private static double at(long[] times, double percentile) {
        return times[(int) (times.length * percentile)] / 1e6;
    }

    private static long[] run(String url, int clients, int seconds) throws Exception {
        long end = System.nanoTime() + Duration.ofSeconds(seconds).toNanos();
        try (var http = HttpClient.newHttpClient(); var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = new ArrayList<Future<ArrayList<Long>>>();
            for (int i = 0; i < clients; i++) {
                results.add(pool.submit(() -> {
                    var times = new ArrayList<Long>();
                    while (System.nanoTime() < end) {
                        var random = ThreadLocalRandom.current();
                        boolean warsaw = random.nextInt(4) == 0;
                        var uri = URI.create(String.format(Locale.ROOT, "%s/facts?lat=%.2f&lon=%.2f", url,
                                warsaw ? 52.23 : random.nextDouble(49.5, 54.3), warsaw ? 21.01 : random.nextDouble(14.5, 23.5)));
                        long start = System.nanoTime();
                        var response = http.send(HttpRequest.newBuilder(uri).header("Accept-Language", "pl").build(),
                                BodyHandlers.ofString());
                        times.add(System.nanoTime() - start);
                        if (response.statusCode() != 200 || !response.body().contains("Czy wiesz")) {
                            throw new IllegalStateException("Unexpected response " + response.statusCode());
                        }
                    }
                    return times;
                }));
            }
            var all = new ArrayList<Long>();
            for (var result : results) {
                all.addAll(result.get());
            }
            return all.stream().mapToLong(Long::longValue).sorted().toArray();
        }
    }
}
