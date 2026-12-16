package ro.unitbv.chatsystem.chat.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.socket.WebSocketHandler;

import java.security.Principal;
import java.util.HashMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class UserHandshakeHandlerTest {

    private final UserHandshakeHandler handler = new UserHandshakeHandler();
    private final WebSocketHandler wsHandler = mock(WebSocketHandler.class);

    private ServletServerHttpRequest request(String userId) {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest("GET", "/ws");
        if (userId != null) {
            servletRequest.addHeader(UserHandshakeHandler.USER_ID_HEADER, userId);
        }
        return new ServletServerHttpRequest(servletRequest);
    }

    @Test
    void determineUserReturnsPrincipalNamedAfterUserId() {
        UUID userId = UUID.randomUUID();

        Principal principal = handler.determineUser(request(userId.toString()), wsHandler, new HashMap<>());

        assertNotNull(principal);
        assertEquals(userId.toString(), principal.getName());
    }

    @Test
    void determineUserReturnsNullWhenHeaderMissing() {
        assertNull(handler.determineUser(request(null), wsHandler, new HashMap<>()));
    }

    @Test
    void determineUserReturnsNullWhenHeaderIsNotUuid() {
        assertNull(handler.determineUser(request("not-a-uuid"), wsHandler, new HashMap<>()));
    }

    @Test
    void determineUserReturnsNullWhenHeaderIsBlank() {
        assertNull(handler.determineUser(request("  "), wsHandler, new HashMap<>()));
    }

    @Test
    void beforeHandshakeRejectsRequestWithoutUserId() {
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();

        boolean result = handler.beforeHandshake(
                request(null),
                new ServletServerHttpResponse(servletResponse),
                wsHandler,
                new HashMap<>());

        assertFalse(result);
        assertEquals(401, servletResponse.getStatus());
    }

    @Test
    void beforeHandshakeRejectsRequestWithInvalidUserId() {
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();

        boolean result = handler.beforeHandshake(
                request("abc"),
                new ServletServerHttpResponse(servletResponse),
                wsHandler,
                new HashMap<>());

        assertFalse(result);
        assertEquals(401, servletResponse.getStatus());
    }

    @Test
    void beforeHandshakeAcceptsValidUserId() {
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();

        boolean result = handler.beforeHandshake(
                request(UUID.randomUUID().toString()),
                new ServletServerHttpResponse(servletResponse),
                wsHandler,
                new HashMap<>());

        assertTrue(result);
        assertEquals(200, servletResponse.getStatus());
    }
}
