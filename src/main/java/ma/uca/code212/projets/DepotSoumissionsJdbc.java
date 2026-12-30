package ma.uca.code212.projets;

import java.sql.*;
import java.util.*;

public final class DepotSoumissionsJdbc {
    private final String url, user, password;

    public DepotSoumissionsJdbc(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public SoumissionVersion inserer(String projet, String version, String commitSha) {
        String sql = "INSERT INTO soumissions (projet, version, commit_sha, statut, product_label) "
                   + "VALUES (?, ?, ?, 'VERIFYING', FALSE) RETURNING id";
        try (Connection c = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, projet);
            ps.setString(2, version);
            ps.setString(3, commitSha);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new SoumissionVersion(rs.getLong(1), projet, version, commitSha,
                    StatutSoumission.VERIFYING, null, null, false);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur persistance soumission : " + e.getMessage(), e);
        }
    }

    public Optional<SoumissionVersion> trouverParProjetEtSha(String projet, String commitSha) {
        String sql = "SELECT id, projet, version, commit_sha, statut, build_number, image_digest, product_label "
                   + "FROM soumissions WHERE projet = ? AND commit_sha = ?";
        try (Connection c = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, projet);
            ps.setString(2, commitSha);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<SoumissionVersion> listerParProjet(String projet) {
        String sql = "SELECT id, projet, version, commit_sha, statut, build_number, image_digest, product_label "
                   + "FROM soumissions WHERE projet = ? ORDER BY id";
        List<SoumissionVersion> list = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, projet);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapper(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public SoumissionVersion mettreAJour(SoumissionVersion s) {
        String sql = "UPDATE soumissions SET statut=?, build_number=?, image_digest=?, product_label=? WHERE id=?";
        try (Connection c = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.statut().name());
            if (s.buildNumber() == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, s.buildNumber());
            ps.setString(3, s.imageDigest());
            ps.setBoolean(4, s.productLabel());
            ps.setLong(5, s.id());
            ps.executeUpdate();
            return s;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private SoumissionVersion mapper(ResultSet rs) throws SQLException {
        int b = rs.getInt("build_number");
        Integer buildNum = rs.wasNull() ? null : b;
        return new SoumissionVersion(
            rs.getLong("id"), rs.getString("projet"), rs.getString("version"),
            rs.getString("commit_sha"), StatutSoumission.valueOf(rs.getString("statut")),
            buildNum, rs.getString("image_digest"), rs.getBoolean("product_label"));
    }
}
