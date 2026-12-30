package ma.uca.code212.projets;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "jenkins-build-provider")
class ContratResultatBuildConsumerPactTest {

    @Pact(consumer = "code212-consumer")
    public V4Pact contratResultatBuild(PactDslWithProvider builder) {
        return builder
            .uponReceiving("GET resultat de build pour un commit")
            .path("/api/builds/sha-v2-bbb")
            .method("GET")
            .willRespondWith()
            .status(200)
            .headers(Map.of("Content-Type", "application/json"))
            .body(new PactDslJsonBody()
                .stringType("commit", "sha-v2-bbb")
                .integerType("buildNumber", 12)
                .booleanType("passed", true))
            .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "contratResultatBuild")
    void consommeLeResultatDeBuild(MockServer mockServer) throws Exception {
        var client = new ClientResultatBuild();
        var dto = client.recuperer(mockServer.getUrl(), "sha-v2-bbb");
        assertEquals("sha-v2-bbb", dto.commit());
        assertEquals(12, dto.buildNumber());
        assertTrue(dto.passed());
    }
}
