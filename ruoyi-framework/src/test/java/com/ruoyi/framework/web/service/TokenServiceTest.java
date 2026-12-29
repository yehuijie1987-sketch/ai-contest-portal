package com.ruoyi.framework.web.service;

import java.util.Map;
import com.nimbusds.jwt.JWTClaimsSet;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenServiceTest
{
    private TokenService service(String secret)
    {
        TokenService service = new TokenService();
        ReflectionTestUtils.setField(service, "secret", secret);
        return service;
    }

    private String create(TokenService service, Map<String, Object> claims)
    {
        return ReflectionTestUtils.invokeMethod(service, "createToken", claims);
    }

    private JWTClaimsSet parse(TokenService service, String token)
    {
        return ReflectionTestUtils.invokeMethod(service, "parseToken", token);
    }

    @Test
    void shouldCreateAndParseHmacToken()
    {
        TokenService service = service("unit-test-only-secret-with-enough-length");
        String token = create(service, Map.of("sub", "tester", "login_user_key", "uuid-1"));
        JWTClaimsSet claims = parse(service, token);
        assertEquals("tester", claims.getSubject());
        assertEquals("uuid-1", claims.getClaim("login_user_key"));
    }

    @Test
    void shouldRejectTamperedToken()
    {
        TokenService service = service("unit-test-only-secret-with-enough-length");
        String token = create(service, Map.of("sub", "tester"));
        String tampered = token.substring(0, token.length() - 1) + (token.endsWith("A") ? "B" : "A");
        assertThrows(IllegalArgumentException.class, () -> parse(service, tampered));
    }

    @Test
    void shouldRejectWrongSigningKeyAndUnsignedToken()
    {
        TokenService service = service("unit-test-only-secret-with-enough-length");
        TokenService other = service("another-test-only-secret-with-enough-length");
        String token = create(service, Map.of("sub", "tester"));
        assertThrows(IllegalArgumentException.class, () -> parse(other, token));
        String unsigned = "eyJhbGciOiJub25lIn0.eyJzdWIiOiJ0ZXN0ZXIifQ.";
        assertThrows(IllegalArgumentException.class, () -> parse(service, unsigned));
    }
}
