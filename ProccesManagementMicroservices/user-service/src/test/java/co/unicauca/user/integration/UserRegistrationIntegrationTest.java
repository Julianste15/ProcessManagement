package co.unicauca.user.integration;

import co.unicauca.user.model.User;
import co.unicauca.user.model.enums.Role;
import co.unicauca.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Registro de un docente y validacion de credenciales contra PostgreSQL real
 * (Testcontainers). Cubre la primera parte del flujo Formato A de la issue #41.
 */
@Testcontainers
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class UserRegistrationIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void registraDocenteYPermiteValidarSusCredenciales() throws Exception {
        Map<String, Object> registerRequest = Map.of(
                "names", "Juan",
                "surnames", "Perez",
                "email", "docente.integracion@unicauca.edu.co",
                "password", "Demo123!",
                "telephone", 3001234567L,
                "career", "SYSTEMS_ENGINEERING",
                "role", "TEACHER");

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("docente.integracion@unicauca.edu.co"));

        User saved = userRepository.findByEmail("docente.integracion@unicauca.edu.co");
        assertNotNull(saved);
        assertEquals(Role.TEACHER, saved.getRole());

        String validCredentials = objectMapper.writeValueAsString(Map.of(
                "email", "docente.integracion@unicauca.edu.co",
                "password", "Demo123!"));
        mockMvc.perform(post("/api/users/validate-credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCredentials))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("docente.integracion@unicauca.edu.co"))
                .andExpect(jsonPath("$.role").value("TEACHER"));

        String wrongCredentials = objectMapper.writeValueAsString(Map.of(
                "email", "docente.integracion@unicauca.edu.co",
                "password", "Incorrecta1!"));
        mockMvc.perform(post("/api/users/validate-credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongCredentials))
                .andExpect(status().isUnauthorized());
    }
}
