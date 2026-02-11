import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class UsernameService {

    private final ConcurrentHashMap<String, Integer> userMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> attemptMap = new ConcurrentHashMap<>();
    private volatile String mostAttemptedUsername = "";
    private final AtomicInteger maxAttempts = new AtomicInteger(0);

    public void registerUser(String username, int userId) {
        userMap.put(username, userId);
    }

    public boolean checkAvailability(String username) {
        attemptMap.putIfAbsent(username, new AtomicInteger(0));
        int currentCount = attemptMap.get(username).incrementAndGet();
        updateMostAttempted(username, currentCount);
        return !userMap.containsKey(username);
    }

    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();

        if (!userMap.containsKey(username)) {
            suggestions.add(username);
            return suggestions;
        }

        for (int i = 1; i <= 5; i++) {
            String candidate = username + i;
            if (!userMap.containsKey(candidate)) {
                suggestions.add(candidate);
            }
        }

        if (username.contains("_")) {
            String dotVersion = username.replace("_", ".");
            if (!userMap.containsKey(dotVersion)) {
                suggestions.add(dotVersion);
            }
        }

        return suggestions;
    }

    public String getMostAttempted() {
        return mostAttemptedUsername;
    }

    private void updateMostAttempted(String username, int currentCount) {
        while (true) {
            int existingMax = maxAttempts.get();
            if (currentCount > existingMax) {
                if (maxAttempts.compareAndSet(existingMax, currentCount)) {
                    mostAttemptedUsername = username;
                    break;
                }
            } else {
                break;
            }
        }
    }

    public static void main(String[] args) {
        UsernameService service = new UsernameService();

        service.registerUser("john_doe", 1);
        service.registerUser("admin", 2);

        System.out.println(service.checkAvailability("john_doe"));
        System.out.println(service.checkAvailability("jane_smith"));
        System.out.println(service.suggestAlternatives("john_doe"));

        service.checkAvailability("admin");
        service.checkAvailability("admin");
        service.checkAvailability("admin");

        System.out.println(service.getMostAttempted());
    }
}
