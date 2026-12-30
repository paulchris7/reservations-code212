package ma.uca.code212.projets;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class ServeurCode212 {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        long delayMs = Long.parseLong(System.getenv().getOrDefault("SIMULATED_DELAY_MS", "0"));
        String version = System.getenv().getOrDefault("APP_VERSION", "V2");
        String commit = System.getenv().getOrDefault("APP_COMMIT", "local");
        String digest = System.getenv().getOrDefault("APP_DIGEST", "local");

        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/health", exchange -> {
            if (delayMs > 0) {
                try { Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
            }
            byte[] body = "ok\n".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(body); }
        });
        server.createContext("/info", exchange -> {
            String json = String.format("{\"version\":\"%s\",\"commit\":\"%s\",\"digest\":\"%s\",\"delayMs\":%d}\n",
                version, commit, digest, delayMs);
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(body); }
        });
        server.start();
        System.out.println("ServeurCode212 démarré sur le port " + port + " (delayMs=" + delayMs + ")");
    }
}
