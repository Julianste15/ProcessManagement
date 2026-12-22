package co.unicauca.evaluation.integration;

import co.unicauca.evaluation.model.Evaluation;
import co.unicauca.evaluation.model.EvaluationAssignment;
import co.unicauca.evaluation.repository.EvaluationAssignmentRepository;
import co.unicauca.evaluation.repository.EvaluationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica contra PostgreSQL real (Testcontainers) que asignar evaluadores
 * persiste una asignacion y crea las dos evaluaciones asociadas (issue #41).
 */
@Testcontainers
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class EvaluationAssignmentIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @DynamicPropertySource
    static void disableDiscovery(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.enabled", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EvaluationAssignmentRepository assignmentRepository;

    @Autowired
    private EvaluationRepository evaluationRepository;

    @Test
    void jefeDeDepartamentoAsignaDosEvaluadoresYPersisteAmbos() throws Exception {
        long projectId = 99L;
        mockMvc.perform(post("/api/evaluation-assignments")
                        .param("projectId", String.valueOf(projectId))
                        .param("evaluator1Email", "evaluador1@unicauca.edu.co")
                        .param("evaluator2Email", "evaluador2@unicauca.edu.co")
                        .header("X-User-Email", "jefe.departamento@unicauca.edu.co")
                        .header("X-User-Role", "TEACHER")
                        .header("X-User-IsDepartmentHead", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.evaluator1Email").value("evaluador1@unicauca.edu.co"))
                .andExpect(jsonPath("$.evaluator2Email").value("evaluador2@unicauca.edu.co"));

        EvaluationAssignment assignment = assignmentRepository.findByProjectId(projectId).orElseThrow();
        assertEquals("evaluador1@unicauca.edu.co", assignment.getEvaluator1Email());
        assertEquals("evaluador2@unicauca.edu.co", assignment.getEvaluator2Email());

        List<Evaluation> evaluations = evaluationRepository.findByProjectId(projectId);
        assertEquals(2, evaluations.size());
        assertTrue(evaluations.stream().anyMatch(e -> "evaluador1@unicauca.edu.co".equals(e.getEvaluatorEmail())));
        assertTrue(evaluations.stream().anyMatch(e -> "evaluador2@unicauca.edu.co".equals(e.getEvaluatorEmail())));
    }

    @Test
    void docenteSinCargoDeJefeNoPuedeAsignarEvaluadores() throws Exception {
        long projectId = 100L;
        mockMvc.perform(post("/api/evaluation-assignments")
                        .param("projectId", String.valueOf(projectId))
                        .param("evaluator1Email", "evaluador1@unicauca.edu.co")
                        .param("evaluator2Email", "evaluador2@unicauca.edu.co")
                        .header("X-User-Email", "docente@unicauca.edu.co")
                        .header("X-User-Role", "TEACHER"))
                .andExpect(status().isForbidden());

        assertTrue(assignmentRepository.findByProjectId(projectId).isEmpty());
        assertTrue(evaluationRepository.findByProjectId(projectId).isEmpty());
    }
}
