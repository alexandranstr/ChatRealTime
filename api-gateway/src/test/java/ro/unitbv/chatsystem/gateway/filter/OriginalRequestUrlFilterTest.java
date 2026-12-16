package ro.unitbv.chatsystem.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR;

class OriginalRequestUrlFilterTest {

    private final OriginalRequestUrlFilter filter = new OriginalRequestUrlFilter();

    @Test
    void storesOriginalRequestUrlAndContinuesChain() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("http://localhost:8080/api/conversations"));
        boolean[] called = {false};
        GatewayFilterChain chain = e -> {
            called[0] = true;
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        Set<URI> originalUrls = exchange.getAttribute(GATEWAY_ORIGINAL_REQUEST_URL_ATTR);
        assertNotNull(originalUrls);
        assertEquals("/api/conversations", originalUrls.iterator().next().getPath());
        assertTrue(called[0]);
    }

    @Test
    void runsFirst() {
        assertEquals(Ordered.HIGHEST_PRECEDENCE, filter.getOrder());
    }
}
