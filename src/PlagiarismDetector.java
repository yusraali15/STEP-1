import java.util.*;

public class PlagiarismDetector {

    private final int n;
    private final Map<String, Set<String>> ngramIndex = new HashMap<>();
    private final Map<String, Set<String>> documentNgrams = new HashMap<>();

    public PlagiarismDetector(int n) {
        this.n = n;
    }

    public void addDocument(String documentId, String content) {
        List<String> tokens = tokenize(content);
        Set<String> ngrams = generateNgrams(tokens);
        documentNgrams.put(documentId, ngrams);

        for (String gram : ngrams) {
            ngramIndex.computeIfAbsent(gram, k -> new HashSet<>()).add(documentId);
        }
    }

    public void analyzeDocument(String documentId) {
        Set<String> ngrams = documentNgrams.get(documentId);
        if (ngrams == null) return;

        Map<String, Integer> matchCounts = new HashMap<>();

        for (String gram : ngrams) {
            Set<String> docs = ngramIndex.get(gram);
            if (docs != null) {
                for (String otherDoc : docs) {
                    if (!otherDoc.equals(documentId)) {
                        matchCounts.put(otherDoc,
                                matchCounts.getOrDefault(otherDoc, 0) + 1);
                    }
                }
            }
        }

        System.out.println("Extracted " + ngrams.size() + " n-grams");

        for (Map.Entry<String, Integer> entry : matchCounts.entrySet()) {
            String otherDoc = entry.getKey();
            int matches = entry.getValue();
            double similarity = (matches * 100.0) / ngrams.size();

            System.out.println("Found " + matches +
                    " matching n-grams with \"" + otherDoc + "\"");
            System.out.printf("Similarity: %.1f%% %s\n",
                    similarity,
                    similarity > 60 ? "(PLAGIARISM DETECTED)"
                            : similarity > 15 ? "(suspicious)"
                            : "");
        }
    }

    private List<String> tokenize(String content) {
        return Arrays.asList(
                content.toLowerCase()
                        .replaceAll("[^a-z0-9 ]", "")
                        .split("\\s+"));
    }

    private Set<String> generateNgrams(List<String> tokens) {
        Set<String> ngrams = new HashSet<>();
        for (int i = 0; i <= tokens.size() - n; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < n; j++) {
                sb.append(tokens.get(i + j)).append(" ");
            }
            ngrams.add(sb.toString().trim());
        }
        return ngrams;
    }

    public static void main(String[] args) {

        PlagiarismDetector detector = new PlagiarismDetector(5);

        String essay1 = "Artificial intelligence is transforming the world of technology and innovation";
        String essay2 = "Artificial intelligence is transforming the world of modern technology and science";
        String essay3 = "The quick brown fox jumps over the lazy dog in the garden";

        detector.addDocument("essay_089.txt", essay1);
        detector.addDocument("essay_092.txt", essay2);
        detector.addDocument("essay_123.txt", essay3);

        detector.analyzeDocument("essay_092.txt");
    }
}
