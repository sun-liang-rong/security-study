package com.sunusn.securitystudy;

import com.sunusn.securitystudy.service.JwtService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityStudyApplicationTests {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private JwtService jwtService;

    @ParameterizedTest
    @CsvSource({"/api/auth/login, admin, 200", "/api/auth/login, user, 200", "/auth/login, admin, 404", "/api/other, admin, 401"})
    void routesRespectApiPrefixAndAuthenticationRules(String path, String username, int expectedStatus) throws Exception {
        String body = "{\"username\":\"%s\",\"password\":\"123456\"}".formatted(username);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(expectedStatus, response.statusCode());
        if (expectedStatus == 200) {
            JsonNode payload = jsonMapper.readTree(response.body());
            assertEquals(200, payload.path("code").asInt());
            assertEquals("success", payload.path("message").asString());
            assertEquals(username, jwtService.parseToken(payload.path("data").path("token").asString()));
        }
    }

}
