package ma.uca.code212.projets;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@Provider("jenkins-build-provider")
@PactFolder("target/pacts")
class ContratResultatBuildProviderPactTest {
    private static FournisseurResultatBuildHttp fournisseur;

    @BeforeAll
    static void start() throws Exception { fournisseur = new FournisseurResultatBuildHttp(); }

    @AfterAll
    static void stop() { if (fournisseur != null) fournisseur.stop(); }

    @BeforeEach
    void before(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("127.0.0.1", fournisseur.port()));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifierContratFournisseur(PactVerificationContext context) {
        context.verifyInteraction();
    }
}
