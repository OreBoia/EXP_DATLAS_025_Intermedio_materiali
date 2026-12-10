import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

// Prova di carico: N consegne contemporanee verso consegne-service (8080) e conta i tentativi
// che consegne-service ha fatto verso tariffe-service (8081). I due servizi devono essere già avviati.
// Uso: java ProvaCarico.java [N]    (N predefinito: 20)
public class ProvaCarico {

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final String CONSEGNE = "http://localhost:8080/consegne";
    private static final String STATISTICHE = "http://localhost:8081/tariffe/statistiche";

    public static void main(String[] args) throws Exception {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 20;

        int prima = richieseTariffe();
        long inizio = System.nanoTime();
        List<Integer> esiti = new ArrayList<>();
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> futuri = IntStream.rangeClosed(1, n)
                    .mapToObj(i -> pool.submit(() -> creaConsegna(i)))
                    .toList();
            for (Future<Integer> futuro : futuri) {
                esiti.add(futuro.get());
            }
        }
        long millisecondi = (System.nanoTime() - inizio) / 1_000_000;
        int dopo = richieseTariffe();

        System.out.println("Esiti HTTP: " + esiti.stream()
                .collect(Collectors.groupingBy(s -> s, TreeMap::new, Collectors.counting())));
        System.out.println("Tentativi verso tariffe-service: " + (dopo - prima));
        System.out.println("Tempo totale: " + millisecondi + " ms");
    }

    private static int creaConsegna(int i) throws Exception {
        String corpo = "{\"cliente\":\"prova-" + i + "\",\"zona\":\"centro\",\"km\":5}";
        HttpRequest richiesta = HttpRequest.newBuilder(URI.create(CONSEGNE))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .timeout(Duration.ofSeconds(30))
                .build();
        return HTTP.send(richiesta, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private static int richieseTariffe() throws Exception {
        HttpRequest richiesta = HttpRequest.newBuilder(URI.create(STATISTICHE)).build();
        String json = HTTP.send(richiesta, HttpResponse.BodyHandlers.ofString()).body();
        return Integer.parseInt(json.replaceAll("\\D", ""));
    }
}
