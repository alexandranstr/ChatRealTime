package ro.unitbv.chatsystem.auth.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import ro.unitbv.chatsystem.auth.entity.User;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-1234";
    private static final String OTHER_SECRET = "other-secret-other-secret-other-secret-12";
    private static final UUID USER_ID = UUID.fromString("1b490b4e-d5a2-4c36-9925-21b25e4b2167");

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET);
        user = new User("ana", "ana@test.ro", "hash");
        ReflectionTestUtils.setField(user, "id", USER_ID);
    }

    @Test
    void constructorRejectsShortSecret() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("too-short"));
    }

    @Test
    void generatedTokenContainsUserIdUsernameAndRole() {
        String token = jwtService.generateToken(user);

        var claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals(USER_ID.toString(), claims.getSubject());
        assertEquals("ana", claims.get("username", String.class));
        assertEquals("USER", claims.get("role", String.class));
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }

    @Test
    void extractUserIdReturnsSubjectOfValidToken() {
        String token = jwtService.generateToken(user);

        assertEquals(USER_ID, jwtService.extractUserId(token));
        assertTrue(jwtService.validateToken(token));
    }

    @Test
    void validateTokenRejectsMalformedToken() {
        assertFalse(jwtService.validateToken("not-a-jwt"));
    }

    @Test
    void validateTokenRejectsTokenSignedWithAnotherSecret() {
        String token = new JwtService(OTHER_SECRET).generateToken(user);

        assertFalse(jwtService.validateToken(token));
    }

    @Test
    void validateTokenRejectsExpiredToken() {
        String token = Jwts.builder()
                .subject(USER_ID.toString())
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        assertFalse(jwtService.validateToken(token));
    }

    @Test
    void extractUserIdRejectsTokenWithoutSubject() {
        String token = Jwts.builder()
                .claim("username", "ana")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        assertThrows(IllegalArgumentException.class, () -> jwtService.extractUserId(token));
        assertFalse(jwtService.validateToken(token));
    }
}
