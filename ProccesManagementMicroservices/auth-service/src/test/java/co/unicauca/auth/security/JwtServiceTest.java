package co.unicauca.auth.security;

import co.unicauca.auth.config.JwtConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-0123456789abcdef0123456789";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtConfig config = new JwtConfig();
        config.setSecret(SECRET);
        config.setExpiration(60000L);
        jwtService = new JwtService(config);
    }

    @Test
    void generaYValidaTokenConEmailYRole() {
        String token = jwtService.generateToken("docente@unicauca.edu.co", "TEACHER", true);

        assertTrue(jwtService.validateToken(token));
        assertEquals("docente@unicauca.edu.co", jwtService.getEmailFromToken(token));
        assertEquals("TEACHER", jwtService.getRoleFromToken(token));
    }

    @Test
    void rechazaTokenInvalidoOFirmadoConOtroSecreto() {
        assertFalse(jwtService.validateToken("token.invalido.firma"));

        JwtConfig otherConfig = new JwtConfig();
        otherConfig.setSecret("another-secret-key-9876543210fedcba9876543210");
        JwtService otherService = new JwtService(otherConfig);
        String foreignToken = otherService.generateToken("otro@unicauca.edu.co", "STUDENT", false);

        assertFalse(jwtService.validateToken(foreignToken));
    }
}
