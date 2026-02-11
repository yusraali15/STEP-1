import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class RealTimeAnalytics {

    static class PageEvent {
        String url;
        String userId;
        String source;

        PageEvent(String url, String userId, String source) {
            this.url = url;
            this.userId = userId;
            this.source = source;
        }
    }

    private final ConcurrentHashMap<String, AtomicInteger> pageViews = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<String>> uniqueVisitors = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> sourceCounts = new ConcurrentHashMap<>();

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public RealTimeAnalytics() {
        scheduler.scheduleAtFixedRate(this::printDashboard, 5, 5, TimeUnit.SECONDS);
    }

    public void processEvent(PageEvent event) {
        pageViews.computeIfAbsent(event.url, k -> new AtomicInteger(0)).incrementAndGet();

        uniqueVisitors.computeIfAbsent(event.url, k -> ConcurrentHashMap.newKeySet())
                .add(event.userId);

        sourceCounts.computeIfAbsent(event.source, k -> new AtomicInteger(0))
                .incrementAndGet();
    }

    public List<Map.Entry<String, AtomicInteger>> getTopPages(int topN) {
        PriorityQueue<Map.Entry<String, AtomicInteger>> minHeap =
                new PriorityQueue<>(Comparator.comparingInt(e -> e.getValue().get()));

        for (Map.Entry<String, AtomicInteger> entry : pageViews.entrySet()) {
            minHeap.offer(entry);
            if (minHeap.size() > topN) {
                minHeap.poll();
            }
        }

        List<Map.Entry<String, AtomicInteger>> result = new ArrayList<>(minHeap);
        result.sort((a, b) -> b.getValue().get() - a.getValue().get());
        return result;
    }

    public void printDashboard() {
        System.out.println("===== DASHBOARD UPDATE =====");

        List<Map.Entry<String, AtomicInteger>> topPages = getTopPages(10);

        System.out.println("Top Pages:");
        int rank = 1;
        for (Map.Entry<String, AtomicInteger> entry : topPages) {
            String url = entry.getKey();
            int views = entry.getValue().get();
            int unique = uniqueVisitors.getOrDefault(url, Collections.emptySet()).size();
            System.out.println(rank++ + ". " + url + " - " + views + " views (" + unique + " unique)");
        }

        System.out.println("Traffic Sources:");
        for (Map.Entry<String, AtomicInteger> entry : sourceCounts.entrySet()) {
            System.out.println(entry.getKey() + " - " + entry.getValue().get());
        }

        System.out.println("============================\n");
    }

    public static void main(String[] args) throws InterruptedException {
        RealTimeAnalytics analytics = new RealTimeAnalytics();

        ExecutorService executor = Executors.newFixedThreadPool(20);

        String[] urls = {"/article/breaking-news", "/sports/championship", "/tech/ai", "/world/politics"};
        String[] sources = {"google", "facebook", "direct", "twitter"};

        for (int i = 1; i <= 100000; i++) {
            int index = i;
            executor.submit(() -> {
                String url = urls[new Random().nextInt(urls.length)];
                String source = sources[new Random().nextInt(sources.length)];
                String user = "user_" + (index % 10000);
                analytics.processEvent(new PageEvent(url, user, source));
            });
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);
    }
}
