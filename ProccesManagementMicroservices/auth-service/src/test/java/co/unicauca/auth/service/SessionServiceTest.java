package co.unicauca.auth.service;

import co.unicauca.auth.dto.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private SessionService sessionService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(sessionService, "userServiceUrl", "http://user-service/api/users");
    }

    @Test
    void validaCredencialesCuandoUserServiceResponde() {
        when(restTemplate.postForObject(
                eq("http://user-service/api/users/validate-credentials"),
                any(LoginRequest.class),
                eq(Object.class)))
                .thenReturn(Map.of("email", "docente@unicauca.edu.co"));

        assertTrue(sessionService.validateCredentials("docente@unicauca.edu.co", "Demo123!"));
    }

    @Test
    void rechazaCredencialesCuandoRespuestaEsNula() {
        when(restTemplate.postForObject(
                eq("http://user-service/api/users/validate-credentials"),
                any(LoginRequest.class),
                eq(Object.class)))
                .thenReturn(null);

        assertFalse(sessionService.validateCredentials("docente@unicauca.edu.co", "Demo123!"));
    }

    @Test
    void devuelveFalsoCuandoUserServiceFalla() {
        when(restTemplate.postForObject(
                eq("http://user-service/api/users/validate-credentials"),
                any(LoginRequest.class),
                eq(Object.class)))
                .thenThrow(new RuntimeException("servicio caido"));

        assertFalse(sessionService.validateCredentials("docente@unicauca.edu.co", "Demo123!"));
    }

    @Test
    void logoutNoLanzaExcepcion() {
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> sessionService.logout());
    }
}
