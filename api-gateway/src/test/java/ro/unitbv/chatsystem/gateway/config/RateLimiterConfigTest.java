package ro.unitbv.chatsystem.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import ro.unitbv.chatsystem.gateway.filter.JwtAuthenticationFilter;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimiterConfigTest {

    private final RateLimiterConfig config = new RateLimiterConfig();

    @Test
    void keyIsUserIdWhenGatewaySetUserHeader() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users/me")
                        .header(JwtAuthenticationFilter.USER_ID_HEADER, "11111111-1111-1111-1111-111111111111")
                        .remoteAddress(new InetSocketAddress("10.0.0.5", 5000)));

        assertEquals("user:11111111-1111-1111-1111-111111111111",
                config.userKeyResolver().resolve(exchange).block());
    }

    @Test
    void keyIsClientIpWhenUserHeaderIsMissing() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login")
                        .remoteAddress(new InetSocketAddress("10.0.0.5", 5000)));

        assertEquals("ip:10.0.0.5", config.userKeyResolver().resolve(exchange).block());
    }

    @Test
    void keyIsClientIpWhenUserHeaderIsBlank() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login")
                        .header(JwtAuthenticationFilter.USER_ID_HEADER, " ")
                        .remoteAddress(new InetSocketAddress("10.0.0.7", 5000)));

        assertEquals("ip:10.0.0.7", config.userKeyResolver().resolve(exchange).block());
    }

    @Test
    void keyIsUnknownWhenNoUserAndNoAddress() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login"));

        assertEquals("ip:unknown", config.userKeyResolver().resolve(exchange).block());
    }
}
