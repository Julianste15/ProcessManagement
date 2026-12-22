package co.unicauca.anteproject.integration;

import co.unicauca.anteproject.domain.model.Anteproject;
import co.unicauca.anteproject.domain.model.AnteprojectStatus;
import co.unicauca.anteproject.domain.ports.out.AnteprojectRepositoryPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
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
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integracion del flujo de anteproyecto (issue #41).
 *
 * PostgreSQL y RabbitMQ son reales (Testcontainers); format-a-service y
 * evaluation-service se sustituyen por un stub HTTP local configurado via
 * las propiedades de OpenFeign.
 */
@Testcontainers
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class AnteprojectFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Container
    @ServiceConnection
    static final RabbitMQContainer RABBITMQ =
            new RabbitMQContainer(DockerImageName.parse("rabbitmq:3.12-management-alpine"));

    private static final AtomicReference<String> EVALUATION_REQUEST = new AtomicReference<>();
    private static HttpServer downstreamStub;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AnteprojectRepositoryPort anteprojectRepository;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) throws IOException {
        downstreamStub = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        downstreamStub.createContext("/api/format-a/", exchange -> respond(exchange,
                "{\"id\":10,\"titulo\":\"Formato aprobado\",\"studentEmail\":\"estudiante@unicauca.edu.co\","
                        + "\"directorEmail\":\"director@unicauca.edu.co\",\"estado\":\"FORMATO_A_ACEPTADO\"}"));
        downstreamStub.createContext("/api/evaluation-assignments", exchange -> {
            EVALUATION_REQUEST.set(exchange.getRequestURI().getQuery());
            respond(exchange, "{\"id\":1,\"projectId\":25}");
        });
        downstreamStub.start();
        int port = downstreamStub.getAddress().getPort();
        String baseUrl = "http://localhost:" + port;
        registry.add("spring.cloud.openfeign.client.config.format-a-service.url", () -> baseUrl);
        registry.add("spring.cloud.openfeign.client.config.evaluation-service.url", () -> baseUrl);
    }

    @AfterAll
    static void stopStub() {
        if (downstreamStub != null) {
            downstreamStub.stop(0);
        }
    }

    private static void respond(HttpExchange exchange, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        } finally {
            exchange.close();
        }
    }

    @Test
    void docenteCreaAnteproyectoYJefeDeDepartamentoAsignaDosEvaluadores() throws Exception {
        Map<String, Object> createRequest = Map.of(
                "formatoAId", 10,
                "titulo", "Sistema de gestion de anteproyectos",
                "directorEmail", "director@unicauca.edu.co");

        MvcResult createResult = mockMvc.perform(post("/api/anteprojects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Email", "director@unicauca.edu.co")
                        .header("X-User-Role", "TEACHER")
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentEmail").value("estudiante@unicauca.edu.co"))
                .andReturn();

        long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/anteprojects/{id}/submit-document", id)
                        .param("documentUrl", "https://storage.unicauca.edu.co/anteproyecto.pdf")
                        .header("X-User-Email", "estudiante@unicauca.edu.co")
                        .header("X-User-Role", "STUDENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        mockMvc.perform(post("/api/anteprojects/{id}/assign-evaluators", id)
                        .param("evaluator1Email", "evaluador1@unicauca.edu.co")
                        .param("evaluator2Email", "evaluador2@unicauca.edu.co")
                        .header("X-User-Email", "jefe.departamento@unicauca.edu.co")
                        .header("X-User-Role", "TEACHER")
                        .header("X-User-IsDepartmentHead", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_EVALUATION"));

        Anteproject persisted = anteprojectRepository.findById(id).orElseThrow();
        assertEquals(AnteprojectStatus.UNDER_EVALUATION, persisted.getStatus());
        assertNotNull(persisted.getDocumentUrl());

        String evaluationQuery = java.net.URLDecoder.decode(EVALUATION_REQUEST.get(),
                StandardCharsets.UTF_8);
        assertTrue(evaluationQuery.contains("projectId=" + id));
        assertTrue(evaluationQuery.contains("evaluator1Email=evaluador1@unicauca.edu.co"));
        assertTrue(evaluationQuery.contains("evaluator2Email=evaluador2@unicauca.edu.co"));
    }
}
