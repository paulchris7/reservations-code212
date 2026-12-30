package ma.uca.code212.projets;

import java.net.URI;
import java.net.http.*;
import java.util.regex.*;

public final class ClientResultatBuild {
    public record ResultatBuildDto(String commit, int buildNumber, boolean passed) {}

    public ResultatBuildDto recuperer(String baseUrl, String commitSha) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/api/builds/" + commitSha))
            .GET()
            .build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IllegalStateException("Statut HTTP inattendu : " + resp.statusCode());
        }
        String body = resp.body();
        String commit = extraire(body, "\"commit\"\\s*:\\s*\"([^\"]+)\"");
        int buildNumber = Integer.parseInt(extraire(body, "\"buildNumber\"\\s*:\\s*(\\d+)"));
        boolean passed = Boolean.parseBoolean(extraire(body, "\"passed\"\\s*:\\s*(true|false)"));
        return new ResultatBuildDto(commit, buildNumber, passed);
    }

    private static String extraire(String json, String regex) {
        Matcher m = Pattern.compile(regex).matcher(json);
        if (!m.find()) throw new IllegalStateException("Champ manquant pour " + regex + " dans " + json);
        return m.group(1);
    }
}
