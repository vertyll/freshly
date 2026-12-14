package com.vertyll.freshly.useraccess.infrastructure.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import static java.util.Objects.requireNonNull;

@ConfigurationProperties(prefix = "application.keycloak")
public record KeycloakRealmProperties(
    String realmUrl,
    String backchannelRealmUrl,
    Admin admin,
    Duration connectTimeout,
    Duration readTimeout
) {
    private static final String REALMS = "/realms/";

    public KeycloakRealmProperties {
        requireNonNull(realmUrl, "application.keycloak.realm-url must be configured");
        requireNonNull(backchannelRealmUrl, "application.keycloak.backchannel-realm-url must be configured");
        requireNonNull(admin, "application.keycloak.admin must be configured");
        requireNonNull(connectTimeout, "application.keycloak.connect-timeout must be configured");
        requireNonNull(readTimeout, "application.keycloak.read-timeout must be configured");
    }

    /** The server the admin client calls: the backchannel address, inside the cluster in production. */
    public String serverUrl() {
        return backchannelRealmUrl.substring(0, backchannelRealmUrl.indexOf(REALMS));
    }

    public String realm() {
        return realmUrl.substring(realmUrl.indexOf(REALMS) + REALMS.length());
    }

    public record Admin(String clientId, String clientSecret) {
        public Admin {
            requireNonNull(clientId, "application.keycloak.admin.client-id must be configured");
            requireNonNull(clientSecret, "application.keycloak.admin.client-secret must be configured");
        }

        @Override
        public String toString() {
            return "Admin[clientId=" + clientId + ", clientSecret=***]";
        }
    }
}
