package ma.uca.code212.projets;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class PersistancePostgresTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private ServiceSoumissions service;

    @BeforeEach
    void init() {
        Flyway flyway = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .cleanDisabled(false)
            .load();
        flyway.clean();
        flyway.migrate();
        service = new ServiceSoumissions(
            new DepotSoumissionsJdbc(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
    }

    @Test
    void uniciteProjetEtRevisionConserveV1EtV2Separement() {
        service.soumettre("code212-app", "V1", "sha-v1-aaa");
        service.soumettre("code212-app", "V2", "sha-v2-bbb");
        assertEquals(2, service.lister("code212-app").size());
        assertThrows(IllegalStateException.class,
            () -> service.soumettre("code212-app", "V1-dup", "sha-v1-aaa"));
    }

    @Test
    void rejetteResultatDeBuildAssocieAUnAutreSha() {
        service.soumettre("code212-app", "V1", "sha-v1-aaa");
        assertThrows(IllegalArgumentException.class,
            () -> service.enregistrerResultatBuild("code212-app", "sha-autre-999", 10, true));
    }

    @Test
    void repetitionDuMemeResultatEstIdempotente() {
        service.soumettre("code212-app", "V2", "sha-v2-bbb");
        var r1 = service.enregistrerResultatBuild("code212-app", "sha-v2-bbb", 12, true);
        var r2 = service.enregistrerResultatBuild("code212-app", "sha-v2-bbb", 12, true);
        assertEquals(StatutSoumission.VERIFIED, r1.statut());
        assertEquals(r1, r2);
    }

    @Test
    void parcoursCompletV1ToFixV2ProductLabelEtV3DeployFailed() {
        service.soumettre("code212-app", "V1", "sha-v1");
        var v1 = service.enregistrerResultatBuild("code212-app", "sha-v1", 1, false);
        assertEquals(StatutSoumission.TO_FIX, v1.statut());

        service.soumettre("code212-app", "V2", "sha-v2");
        service.enregistrerResultatBuild("code212-app", "sha-v2", 2, true);
        service.approuverImage("code212-app", "sha-v2", "sha256:digest-v2");
        var v2Ready = service.enregistrerRecette("code212-app", "sha-v2", "sha256:digest-v2", true);
        assertEquals(StatutSoumission.READY, v2Ready.statut());
        var v2Label = service.attribuerProductLabel("code212-app", "sha-v2");
        assertTrue(v2Label.productLabel());

        service.soumettre("code212-app", "V3", "sha-v3");
        service.enregistrerResultatBuild("code212-app", "sha-v3", 3, true);
        service.approuverImage("code212-app", "sha-v3", "sha256:digest-v3");
        var v3Fail = service.enregistrerRecette("code212-app", "sha-v3", "sha256:digest-v3", false);
        assertEquals(StatutSoumission.DEPLOY_FAILED, v3Fail.statut());
    }

    @Test
    void refuseProductLabelAvantEtatReady() {
        service.soumettre("code212-app", "V2", "sha-v2");
        service.enregistrerResultatBuild("code212-app", "sha-v2", 2, true);
        assertThrows(IllegalStateException.class,
            () -> service.attribuerProductLabel("code212-app", "sha-v2"));
    }
}
