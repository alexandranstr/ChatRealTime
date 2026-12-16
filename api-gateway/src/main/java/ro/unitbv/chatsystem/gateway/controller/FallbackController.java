package ro.unitbv.chatsystem.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    private static final Map<String, String> SERVICE_NAMES = Map.of(
            "auth-service", "Auth service",
            "chat-service", "Chat service");

    @RequestMapping("/{service}")
    public Mono<ResponseEntity<Map<String, Object>>> fallback(
            @PathVariable String service,
            ServerWebExchange exchange) {

        HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
        String serviceName = SERVICE_NAMES.getOrDefault(service, "Service");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", serviceName + " is temporarily unavailable, please try again later");
        body.put("path", originalPath(exchange));

        return Mono.just(ResponseEntity.status(status).body(body));
    }

    private String originalPath(ServerWebExchange exchange) {
        Set<URI> originalUrls = exchange.getAttribute(GATEWAY_ORIGINAL_REQUEST_URL_ATTR);
        if (originalUrls != null && !originalUrls.isEmpty()) {
            return originalUrls.iterator().next().getPath();
        }
        return exchange.getRequest().getURI().getPath();
    }
}
