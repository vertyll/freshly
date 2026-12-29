package com.vertyll.freshly.useraccess.infrastructure.keycloak;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.jboss.resteasy.client.jaxrs.internal.ResteasyClientBuilderImpl;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.JacksonProvider;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.admin.client.spi.ResteasyClientClassicProvider;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vertyll.freshly.useraccess.infrastructure.config.KeycloakRealmProperties;

/**
 * The admin client. Its RESTEasy client is the one Keycloak's builder makes by default —
 * the same pool and the same JSON provider — with the connect and read timeouts of
 * {@code spring.http.clients}, which the default leaves unbounded.
 */
@Configuration
public class KeycloakRoleDirectoryConfig {
    public static final String USERACCESS_KEYCLOAK = "userAccessKeycloakClient";

    @Bean(name = USERACCESS_KEYCLOAK, destroyMethod = "close")
    Keycloak userAccessKeycloakClient(KeycloakRealmProperties properties, HttpClientSettings httpClients) {
        return KeycloakBuilder.builder()
            .serverUrl(properties.serverUrl())
            .realm(properties.realm())
            .grantType(OAuth2Constants.CLIENT_CREDENTIALS)
            .clientId(properties.admin().clientId())
            .clientSecret(properties.admin().clientSecret())
            .resteasyClient(
                timed(ResteasyClientClassicProvider.createClientBuilder(), httpClients).build()
                    .register(JacksonProvider.class, 100)
            )
            .build();
    }

    private static ResteasyClientBuilderImpl timed(ResteasyClientBuilderImpl client, HttpClientSettings httpClients) {
        Duration connectTimeout = httpClients.connectTimeout();
        if (connectTimeout != null) {
            client.connectTimeout(connectTimeout.toMillis(), TimeUnit.MILLISECONDS);
        }
        Duration readTimeout = httpClients.readTimeout();
        if (readTimeout != null) {
            client.readTimeout(readTimeout.toMillis(), TimeUnit.MILLISECONDS);
        }
        return client;
    }
}
