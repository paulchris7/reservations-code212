package ma.uca.code212.projets;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class FournisseurResultatBuildHttp {
    // Basculer a true pour retablir le champ commit conforme au contrat Pact.
    public static final boolean INCLURE_COMMIT = false;

    private final HttpServer server;

    public FournisseurResultatBuildHttp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/builds/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String sha = path.substring(path.lastIndexOf('/') + 1);
            String json = INCLURE_COMMIT
                ? String.format("{\"commit\":\"%s\",\"buildNumber\":12,\"passed\":true}", sha)
                : "{\"buildNumber\":12,\"passed\":true}";
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
        });
        server.start();
    }

    public int port() { return server.getAddress().getPort(); }
    public void stop() { server.stop(0); }
}
