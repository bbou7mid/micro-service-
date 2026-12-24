package com.peerlearn.gateway.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Un petit serveur joue le role de Keycloak et publie sa cle publique. */
class KeycloakTokenVerifierTest {

    private static final String ISSUER = "http://keycloak.test/realms/peerlearn";
    private static RSAKey key;
    private static HttpServer server;
    private static KeycloakTokenVerifier verifier;

    @BeforeAll
    static void start() throws Exception {
        key = new RSAKeyGenerator(2048).keyID("k1").generate();
        byte[] body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/certs", exchange -> {
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        verifier = new KeycloakTokenVerifier(true, "http://localhost:" + server.getAddress().getPort() + "/certs", ISSUER);
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    private static JWTClaimsSet claims(String issuer, long expiresInMs) {
        return new JWTClaimsSet.Builder().subject("u1").issuer(issuer).claim("accountId", 12L)
                .expirationTime(new Date(System.currentTimeMillis() + expiresInMs)).build();
    }

    private static String rsa(RSAKey signingKey, JWTClaimsSet claims) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("k1").build(), claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
    }

    @Test
    void acceptsATokenSignedByKeycloak() throws Exception {
        assertThat(verifier.verify(rsa(key, claims(ISSUER, 60_000)))).containsEntry("accountId", 12L);
    }

    @Test
    void rejectsForgedExpiredAndForeignTokens() throws Exception {
        String otherKey = rsa(new RSAKeyGenerator(2048).keyID("k1").generate(), claims(ISSUER, 60_000));
        String expired = rsa(key, claims(ISSUER, -120_000));
        String otherIssuer = rsa(key, claims("http://autre.test", 60_000));
        String unsigned = new PlainJWT(claims(ISSUER, 60_000)).serialize();
        SignedJWT hmac = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims(ISSUER, 60_000));
        hmac.sign(new MACSigner("peerlearn-dev-secret-key-change-in-production-2026-mt41"));
        for (String token : new String[]{otherKey, expired, otherIssuer, unsigned, hmac.serialize()}) {
            assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(Exception.class);
        }
    }
}
