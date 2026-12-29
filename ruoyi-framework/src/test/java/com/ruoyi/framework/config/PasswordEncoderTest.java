package com.ruoyi.framework.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordEncoderTest
{
    @Test
    void shouldHashAndVerifyPasswordWithBcrypt()
    {
        PasswordEncoder encoder = new SecurityConfig().bCryptPasswordEncoder();
        String raw = "unit-test-password";
        String first = encoder.encode(raw);
        String second = encoder.encode(raw);
        assertNotEquals(raw, first);
        assertNotEquals(first, second);
        assertTrue(first.startsWith("$2"));
        assertTrue(encoder.matches(raw, first));
    }
}
