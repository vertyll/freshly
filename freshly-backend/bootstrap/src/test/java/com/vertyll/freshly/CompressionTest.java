package com.vertyll.freshly;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** The catalogue as the embedded server sends it, which compresses no answer whose {@code ETag} is strong. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CompressionTest {

    @LocalServerPort
    private int port;

    @Test
    void theCatalogueIsCompressedAndNotSentAgainWhileItStaysTheSame() throws IOException, InterruptedException {
        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpResponse<Void> first = http.send(catalogue().build(), HttpResponse.BodyHandlers.discarding());
            String etag = first.headers().firstValue(HttpHeaders.ETAG).orElseThrow();
            HttpResponse<Void> second = http.send(
                catalogue().header(HttpHeaders.IF_NONE_MATCH, etag).build(),
                HttpResponse.BodyHandlers.discarding()
            );

            assertThat(first.headers().allValues(HttpHeaders.CONTENT_ENCODING)).containsExactly("gzip");
            assertThat(second.statusCode()).isEqualTo(HttpStatus.NOT_MODIFIED.value());
        }
    }

    private HttpRequest.Builder catalogue() {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/translations/en"))
            .header(HttpHeaders.ACCEPT_ENCODING, "gzip");
    }
}
