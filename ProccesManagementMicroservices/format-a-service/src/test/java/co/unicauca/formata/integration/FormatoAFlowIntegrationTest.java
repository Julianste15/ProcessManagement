package co.unicauca.formata.integration;

import co.unicauca.formata.model.EstadoProyecto;
import co.unicauca.formata.model.FormatoA;
import co.unicauca.formata.repository.FormatARepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integracion del flujo de Formato A (issue #41).
 *
 * Levanta PostgreSQL y RabbitMQ reales con Testcontainers y sustituye
 * unicamente el user-service por un stub HTTP local.
 */
@Testcontainers
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "user.service.url=http://user-service/api/users",
        "format-a.storage.path=target/test-storage"
})
@AutoConfigureMockMvc
class FormatoAFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Container
    @ServiceConnection
    static final RabbitMQContainer RABBITMQ =
            new RabbitMQContainer(DockerImageName.parse("rabbitmq:3.12-management-alpine"));

    private static HttpServer userServiceStub;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FormatARepository formatoARepository;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) throws IOException {
        userServiceStub = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        userServiceStub.createContext("/api/users/", exchange -> {
            byte[] body = "{\"email\":\"stub@unicauca.edu.co\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(body);
            } finally {
                exchange.close();
            }
        });
        userServiceStub.start();
        int port = userServiceStub.getAddress().getPort();
        registry.add("spring.cloud.discovery.client.simple.instances.user-service[0].uri",
                () -> "http://localhost:" + port);
    }

    @AfterAll
    static void stopStub() {
        if (userServiceStub != null) {
            userServiceStub.stop(0);
        }
    }

    @Test
    void docenteEnviaYCoordinadorApruebaFormatoA() throws Exception {
        long id = submitFormatA("estudiante.aprobado@unicauca.edu.co", "director.aprobado@unicauca.edu.co");

        MvcResult result = mockMvc.perform(put("/api/format-a/{id}/evaluate", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Email", "coordinador@unicauca.edu.co")
                        .header("X-User-Role", "COORDINATOR")
                        .content("{\"estado\":\"FORMATO_A_ACEPTADO\",\"observaciones\":\"Cumple los criterios\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.estado").value("FORMATO_A_ACEPTADO"))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals("FORMATO_A_ACEPTADO", response.get("estado").asText());

        FormatoA persisted = formatoARepository.findById(id).orElseThrow();
        assertEquals(EstadoProyecto.FORMATO_A_ACEPTADO, persisted.getEstado());
    }

    @Test
    void estudianteNoPuedeAprobarSuPropioFormatoA() throws Exception {
        long id = submitFormatA("estudiante.rechazado@unicauca.edu.co", "director.rechazado@unicauca.edu.co");

        mockMvc.perform(put("/api/format-a/{id}/evaluate", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Email", "estudiante.rechazado@unicauca.edu.co")
                        .header("X-User-Role", "STUDENT")
                        .content("{\"estado\":\"FORMATO_A_ACEPTADO\",\"observaciones\":\"Autoaprobacion\"}"))
                .andExpect(status().isForbidden());

        FormatoA persisted = formatoARepository.findById(id).orElseThrow();
        assertEquals(EstadoProyecto.FORMATO_A_EN_EVALUACION, persisted.getEstado());
    }

    private long submitFormatA(String studentEmail, String directorEmail) throws Exception {
        Map<String, Object> request = Map.of(
                "titulo", "Sistema de gestion de anteproyectos",
                "modalidad", "INVESTIGACION",
                "directorEmail", directorEmail,
                "studentEmail", studentEmail,
                "objetivoGeneral", "Disenar un sistema para gestionar anteproyectos",
                "objetivosEspecificos", List.of("Registrar anteproyectos", "Asignar evaluadores"),
                "archivoPDF", "storage/formata/formato.pdf");

        MvcResult result = mockMvc.perform(post("/api/format-a/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Email", directorEmail)
                        .header("X-User-Role", "TEACHER")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FORMATO_A_EN_EVALUACION"))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("id").asLong();
    }
}
