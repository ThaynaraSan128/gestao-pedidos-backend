package br.com.academia.gestaopedidos;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.mysql.MySQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GestaoPedidosApplicationTests {
    @LocalServerPort
    private int port;

    @Autowired
    private BuildProperties build;

    @Autowired(required = false)
    private GitProperties git;

    @TestConfiguration(proxyBeanMethods = false)
    static class MySqlTestConfiguration {
        @Bean
        @ServiceConnection
        MySQLContainer mysqlContainer() {
            return new MySQLContainer("mysql:8.4");
        }
    }

    @Test
    void statusReportsTheMavenBuildAndOnlyPublicFields() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/status")).build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        Map<String, Object> status = JsonPath.parse(response.body()).read("$");
        assertThat(status).containsOnlyKeys("application", "version", "status", "environment", "commit");
        assertThat(build.getVersion()).isNotBlank();
        assertThat(status)
                .containsEntry("application", "gestao-pedidos-backend")
                .containsEntry("version", build.getVersion())
                .containsEntry("status", "ok")
                .containsEntry("environment", "test");
        if (git != null) {
            assertThat(status).containsEntry("commit", git.getCommitId());
        }
    }
}
