import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class FlashSaleInventoryManager {

    private final ConcurrentHashMap<String, AtomicInteger> inventory = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ConcurrentLinkedQueue<Integer>> waitingList = new ConcurrentHashMap<>();

    public void addProduct(String productId, int stock) {
        inventory.put(productId, new AtomicInteger(stock));
        waitingList.put(productId, new ConcurrentLinkedQueue<>());
    }

    public int checkStock(String productId) {
        AtomicInteger stock = inventory.get(productId);
        return stock != null ? stock.get() : 0;
    }

    public String purchaseItem(String productId, int userId) {
        AtomicInteger stock = inventory.get(productId);
        if (stock == null) {
            return "Product does not exist";
        }

        while (true) {
            int currentStock = stock.get();

            if (currentStock <= 0) {
                ConcurrentLinkedQueue<Integer> queue = waitingList.get(productId);
                queue.add(userId);
                return "Out of stock. Added to waiting list. Position #" + queue.size();
            }

            if (stock.compareAndSet(currentStock, currentStock - 1)) {
                return "Success, " + (currentStock - 1) + " units remaining";
            }
        }
    }

    public void restock(String productId, int quantity) {
        AtomicInteger stock = inventory.get(productId);
        if (stock == null) return;

        ConcurrentLinkedQueue<Integer> queue = waitingList.get(productId);

        for (int i = 0; i < quantity; i++) {
            Integer user = queue.poll();
            if (user == null) {
                stock.incrementAndGet();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        FlashSaleInventoryManager manager = new FlashSaleInventoryManager();
        manager.addProduct("IPHONE15_256GB", 100);

        ExecutorService executor = Executors.newFixedThreadPool(200);

        for (int i = 1; i <= 50000; i++) {
            final int userId = i;
            executor.submit(() -> {
                String result = manager.purchaseItem("IPHONE15_256GB", userId);
                System.out.println("User " + userId + ": " + result);
            });
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        System.out.println("Final Stock: " + manager.checkStock("IPHONE15_256GB"));
    }
}
