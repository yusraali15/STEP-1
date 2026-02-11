import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class DNSCache {

    private static class DNSEntry {
        String domain;
        String ipAddress;
        long expiryTime;

        DNSEntry(String domain, String ipAddress, long ttlSeconds) {
            this.domain = domain;
            this.ipAddress = ipAddress;
            this.expiryTime = System.currentTimeMillis() + ttlSeconds * 1000;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
    }

    private final int capacity;
    private final Map<String, DNSEntry> cache;
    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor();
    private final AtomicLong hits = new AtomicLong(0);
    private final AtomicLong misses = new AtomicLong(0);
    private final AtomicLong totalLookupTime = new AtomicLong(0);
    private final AtomicLong totalRequests = new AtomicLong(0);

    public DNSCache(int capacity) {
        this.capacity = capacity;

        this.cache = Collections.synchronizedMap(
                new LinkedHashMap<String, DNSEntry>(capacity, 0.75f, true) {
                    protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                        return size() > DNSCache.this.capacity;
                    }
                });

        cleaner.scheduleAtFixedRate(this::removeExpiredEntries, 5, 5, TimeUnit.SECONDS);
    }

    public String resolve(String domain) {
        long start = System.nanoTime();
        totalRequests.incrementAndGet();

        DNSEntry entry;
        synchronized (cache) {
            entry = cache.get(domain);
            if (entry != null && !entry.isExpired()) {
                hits.incrementAndGet();
                totalLookupTime.addAndGet(System.nanoTime() - start);
                return entry.ipAddress;
            }
        }

        misses.incrementAndGet();
        String ip = queryUpstreamDNS(domain);
        long ttl = 300;

        synchronized (cache) {
            cache.put(domain, new DNSEntry(domain, ip, ttl));
        }

        totalLookupTime.addAndGet(System.nanoTime() - start);
        return ip;
    }

    private void removeExpiredEntries() {
        synchronized (cache) {
            Iterator<Map.Entry<String, DNSEntry>> iterator = cache.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, DNSEntry> entry = iterator.next();
                if (entry.getValue().isExpired()) {
                    iterator.remove();
                }
            }
        }
    }

    private String queryUpstreamDNS(String domain) {
        try {
            Thread.sleep(100);
        } catch (InterruptedException ignored) {
        }
        return "192.168.1." + new Random().nextInt(255);
    }

    public String getCacheStats() {
        long total = totalRequests.get();
        long hitCount = hits.get();
        double hitRate = total == 0 ? 0 : (hitCount * 100.0 / total);
        double avgLookupMs = total == 0 ? 0 :
                (totalLookupTime.get() / 1_000_000.0) / total;

        return String.format("Hit Rate: %.2f%%, Avg Lookup Time: %.2fms",
                hitRate, avgLookupMs);
    }

    public static void main(String[] args) throws InterruptedException {
        DNSCache cache = new DNSCache(100);

        System.out.println("Resolve google.com: " + cache.resolve("google.com"));
        System.out.println("Resolve google.com: " + cache.resolve("google.com"));

        Thread.sleep(301000);

        System.out.println("Resolve google.com: " + cache.resolve("google.com"));
        System.out.println(cache.getCacheStats());
    }
}
