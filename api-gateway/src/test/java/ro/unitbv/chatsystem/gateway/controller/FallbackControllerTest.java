package ro.unitbv.chatsystem.gateway.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;

import java.net.URI;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class FallbackControllerTest {

    private final FallbackController controller = new FallbackController();

    @Test
    void returnsServiceUnavailableWithOriginalPath() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/fallback/chat-service"));
        ServerWebExchangeUtils.addOriginalRequestUrl(exchange, URI.create("http://localhost:8080/api/conversations"));

        ResponseEntity<Map<String, Object>> response = controller.fallback("chat-service", exchange).block();

        assertNotNull(response);
        assertEquals(503, response.getStatusCode().value());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertNotNull(body.get("timestamp"));
        assertEquals(503, body.get("status"));
        assertEquals("Service Unavailable", body.get("error"));
        assertEquals("Chat service is temporarily unavailable, please try again later", body.get("message"));
        assertEquals("/api/conversations", body.get("path"));
    }

    @Test
    void namesAuthService() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/fallback/auth-service"));

        ResponseEntity<Map<String, Object>> response = controller.fallback("auth-service", exchange).block();

        assertNotNull(response);
        assertEquals("Auth service is temporarily unavailable, please try again later", response.getBody().get("message"));
    }

    @Test
    void usesRequestPathAndGenericNameWhenUnknown() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/fallback/other"));

        ResponseEntity<Map<String, Object>> response = controller.fallback("other", exchange).block();

        assertNotNull(response);
        assertEquals("Service is temporarily unavailable, please try again later", response.getBody().get("message"));
        assertEquals("/fallback/other", response.getBody().get("path"));
    }
}
