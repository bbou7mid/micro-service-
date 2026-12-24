package esprit.peerlearn.tutoring_service.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Map;
import java.util.Set;

/**
 * Verifie un jeton emis par Keycloak : signature RS256 (cles publiques du realm), emetteur et expiration.
 * Les cles sont lues au premier jeton puis gardees en cache : le service demarre meme sans Keycloak.
 */
@Component
public class KeycloakTokenVerifier {

    private final DefaultJWTProcessor<SecurityContext> processor;

    public KeycloakTokenVerifier(
            @Value("${auth.keycloak.enabled:false}") boolean enabled,
            @Value("${auth.keycloak.jwk-set-uri:http://localhost:8180/realms/peerlearn/protocol/openid-connect/certs}") String jwkSetUri,
            @Value("${auth.keycloak.issuer-uri:http://localhost:8180/realms/peerlearn}") String issuer
    ) throws MalformedURLException {
        if (!enabled) {
            this.processor = null;
            return;
        }
        JWKSource<SecurityContext> keys = JWKSourceBuilder
                .create(new URL(jwkSetUri), new DefaultResourceRetriever(2000, 3000))
                .retrying(true)
                .build();
        this.processor = new DefaultJWTProcessor<>();
        this.processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, keys));
        this.processor.setJWTClaimsSetVerifier(new DefaultJWTClaimsVerifier<>(
                new JWTClaimsSet.Builder().issuer(issuer).build(), Set.of("sub", "exp")));
    }

    public boolean isEnabled() {
        return processor != null;
    }

    /** Retourne les claims du jeton, ou leve une exception s'il n'est pas valable. */
    public Map<String, Object> verify(String token) throws Exception {
        return processor.process(token, null).getClaims();
    }
}
