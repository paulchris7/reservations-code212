package ma.uca.code212.projets;

public record SoumissionVersion(
    long id,
    String projet,
    String version,
    String commitSha,
    StatutSoumission statut,
    Integer buildNumber,
    String imageDigest,
    boolean productLabel
) {}
