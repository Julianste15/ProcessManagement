package co.unicauca.notification.factory;

import co.unicauca.anteproject.events.AnteprojectSubmittedEvent;
import co.unicauca.notification.dto.EmailMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationFactoryTest {

    private NotificationFactory factory;

    @BeforeEach
    void setUp() {
        factory = new NotificationFactory();
        ReflectionTestUtils.setField(factory, "coordinatorEmail", "coordinador@unicauca.edu.co");
        ReflectionTestUtils.setField(factory, "systemName", "Sistema de Procesos");
    }

    @Test
    void creaMensajeDeFormatoAEnviadoParaCoordinador() {
        EmailMessage message = factory.createFormatoASubmittedMessage(
                7L, "Mi proyecto", "director@unicauca.edu.co", "INVESTIGACION", 1);

        assertEquals("coordinador@unicauca.edu.co", message.getTo());
        assertTrue(message.getSubject().contains("Mi proyecto"));
        assertTrue(message.getMessage().contains("ID: 7"));
    }

    @Test
    void creaMensajeDeFormatoAEvaluadoConYsinObservaciones() {
        EmailMessage withObservations = factory.createFormatoAEvaluatedMessage(
                "estudiante@unicauca.edu.co", 7L, "Mi proyecto", "FORMATO_A_ACEPTADO", "Cumple");
        assertEquals("estudiante@unicauca.edu.co", withObservations.getTo());
        assertTrue(withObservations.getMessage().contains("Cumple"));

        EmailMessage withoutObservations = factory.createFormatoAEvaluatedMessage(
                "estudiante@unicauca.edu.co", 7L, "Mi proyecto", "FORMATO_A_RECHAZADO", "");
        assertTrue(withoutObservations.getMessage().contains("Sin observaciones"));
    }

    @Test
    void creaMensajeDeReintento() {
        EmailMessage message = factory.createFormatoARetryMessage(8L, "Otro proyecto", "director@unicauca.edu.co", 2);

        assertEquals("coordinador@unicauca.edu.co", message.getTo());
        assertTrue(message.getSubject().contains("Reintentado"));
        assertTrue(message.getMessage().contains("Número de Intento: 2"));
    }

    @Test
    void creaMensajesDeAsignacionYAnteproyectoEnEvaluacion() {
        EmailMessage evaluator = factory.createEvaluatorAssignmentMessage(
                "evaluador@unicauca.edu.co", "Anteproyecto X");
        assertEquals("evaluador@unicauca.edu.co", evaluator.getTo());
        assertTrue(evaluator.getMessage().contains("Anteproyecto X"));

        EmailMessage inEvaluation = factory.createAnteprojectInEvaluationMessage(
                "estudiante@unicauca.edu.co", "Anteproyecto X");
        assertEquals("estudiante@unicauca.edu.co", inEvaluation.getTo());
        assertTrue(inEvaluation.getMessage().contains("Anteproyecto X"));
    }

    @Test
    void creaMensajeParaJefeDeDepartamentoConDatosCompletosEIncompletos() {
        AnteprojectSubmittedEvent complete = new AnteprojectSubmittedEvent(
                15L, "estudiante@unicauca.edu.co", LocalDateTime.of(2026, 1, 10, 8, 0),
                "https://storage/anteproyecto.pdf");
        EmailMessage completeMessage = factory.createDepartmentHeadNotificationMessage(
                "jefe@unicauca.edu.co", complete);
        assertEquals("jefe@unicauca.edu.co", completeMessage.getTo());
        assertTrue(completeMessage.getMessage().contains("estudiante@unicauca.edu.co"));
        assertTrue(completeMessage.getMessage().contains("https://storage/anteproyecto.pdf"));

        AnteprojectSubmittedEvent incomplete = new AnteprojectSubmittedEvent(16L, null, null, null);
        EmailMessage incompleteMessage = factory.createDepartmentHeadNotificationMessage(
                "jefe@unicauca.edu.co", incomplete);
        assertTrue(incompleteMessage.getMessage().contains("No especificado"));
        assertTrue(incompleteMessage.getMessage().contains("No especificada"));
        assertTrue(incompleteMessage.getMessage().contains("No disponible"));
    }
}
