package com.ruoyi.contest.service;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class InitialCredentialServiceTest {
    private final InitialCredentialService service=new InitialCredentialService(new JdbcTemplate(),"unit-test-credential-secret");
    @Test
    void encryptedPasswordRoundTripsAndCiphertextDiffers() {
        String password=service.randomPassword();
        String a=service.encrypt(password),b=service.encrypt(password);
        assertNotEquals(password,a);
        assertNotEquals(a,b);
        assertEquals(password,service.decrypt(a));
        assertEquals(password,service.decrypt(b));
    }
    @Test
    void randomPasswordsAreUniqueAndLoginCompatible() {
        var values=new HashSet<String>();
        for (int i=0;i<50;i++) {
            String value=service.randomPassword();
            assertEquals(14,value.length());
            assertTrue(value.matches("[A-Za-z0-9@]+"));
            values.add(value);
        }
        assertEquals(50,values.size());
    }
}
