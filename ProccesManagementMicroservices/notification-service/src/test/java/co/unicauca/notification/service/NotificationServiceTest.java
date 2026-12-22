package co.unicauca.notification.service;

import co.unicauca.anteproject.events.AnteprojectSubmittedEvent;
import co.unicauca.notification.client.UserServiceClient;
import co.unicauca.notification.dto.EmailMessage;
import co.unicauca.notification.events.EvaluatorAssignmentEvent;
import co.unicauca.notification.factory.NotificationFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private EmailService emailService;

    @Mock
    private NotificationFactory notificationFactory;

    @Mock
    private UserServiceClient userServiceClient;

    @InjectMocks
    private NotificationService notificationService;

    private final EmailMessage sample = new EmailMessage("to@unicauca.edu.co", "Asunto", "Mensaje");

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(notificationService, "notificationsEnabled", true);
    }

    @Test
    void enviaNotificacionDeFormatoAEnviado() {
        when(notificationFactory.createFormatoASubmittedMessage(anyLong(), anyString(), anyString(), anyString(), anyInt()))
                .thenReturn(sample);

        notificationService.notifyFormatoAEnviado(1L, "Titulo", "director@unicauca.edu.co", "INVESTIGACION", 1);

        verify(emailService).sendEmail(sample);
    }

    @Test
    void enviaNotificacionDeFormatoAEvaluadoATodosLosDestinatarios() {
        when(notificationFactory.createFormatoAEvaluatedMessage(anyString(), anyLong(), anyString(), anyString(), anyString()))
                .thenReturn(sample);

        notificationService.notifyFormatoAEvaluado(1L, "Titulo", "director@unicauca.edu.co",
                "codirector@unicauca.edu.co", "estudiante@unicauca.edu.co", "FORMATO_A_ACEPTADO", "Bien");

        verify(emailService, times(3)).sendEmail(sample);
    }

    @Test
    void enviaSoloAlDirectorCuandoNoHayCodirectorNiEstudiante() {
        when(notificationFactory.createFormatoAEvaluatedMessage(anyString(), anyLong(), anyString(), anyString(), anyString()))
                .thenReturn(sample);

        notificationService.notifyFormatoAEvaluado(1L, "Titulo", "director@unicauca.edu.co",
                null, "", "FORMATO_A_RECHAZADO", "Corregir");

        verify(emailService, times(1)).sendEmail(sample);
    }

    @Test
    void enviaNotificacionDeReintentoYGenerica() {
        when(notificationFactory.createFormatoARetryMessage(anyLong(), anyString(), anyString(), anyInt()))
                .thenReturn(sample);

        notificationService.notifyFormatoAReintentado(1L, "Titulo", "director@unicauca.edu.co", 2);
        notificationService.sendGenericNotification("to@unicauca.edu.co", "Asunto", "Mensaje");

        verify(emailService, times(1)).sendEmail(sample);
        verify(emailService, times(2)).sendEmail(any(EmailMessage.class));
    }

    @Test
    void notificaAsignacionDeEvaluadoresConYAproximados() {
        when(notificationFactory.createEvaluatorAssignmentMessage(anyString(), anyString())).thenReturn(sample);
        when(notificationFactory.createAnteprojectInEvaluationMessage(anyString(), anyString())).thenReturn(sample);

        EvaluatorAssignmentEvent complete = new EvaluatorAssignmentEvent(
                1L, "Anteproyecto", "e1@unicauca.edu.co", "e2@unicauca.edu.co",
                "director@unicauca.edu.co", "estudiante@unicauca.edu.co");
        notificationService.notifyEvaluatorAssignment(complete);
        verify(emailService, times(4)).sendEmail(sample);

        EvaluatorAssignmentEvent minimal = new EvaluatorAssignmentEvent(
                2L, "Anteproyecto", "e1@unicauca.edu.co", "e2@unicauca.edu.co", null, null);
        notificationService.notifyEvaluatorAssignment(minimal);
        verify(emailService, times(6)).sendEmail(sample);
    }

    @Test
    void notificaAlJefeDeDepartamentoCuandoExiste() {
        AnteprojectSubmittedEvent event = new AnteprojectSubmittedEvent(
                1L, "estudiante@unicauca.edu.co", LocalDateTime.now(), "https://storage/doc.pdf");
        when(userServiceClient.getCurrentDepartmentHeadEmail()).thenReturn("jefe@unicauca.edu.co");
        when(notificationFactory.createDepartmentHeadNotificationMessage(anyString(), any())).thenReturn(sample);

        notificationService.notifyDepartmentHead(event);

        verify(emailService).sendEmail(sample);
    }

    @Test
    void omiteNotificacionAlJefeSiNoHayJefeAsignado() {
        AnteprojectSubmittedEvent event = new AnteprojectSubmittedEvent(
                1L, "estudiante@unicauca.edu.co", LocalDateTime.now(), "https://storage/doc.pdf");
        when(userServiceClient.getCurrentDepartmentHeadEmail()).thenReturn(null);

        notificationService.notifyDepartmentHead(event);

        verify(emailService, never()).sendEmail(any());
    }

    @Test
    void respetaBanderaDeNotificacionesDeshabilitadas() {
        ReflectionTestUtils.setField(notificationService, "notificationsEnabled", false);

        notificationService.notifyFormatoAEnviado(1L, "Titulo", "director@unicauca.edu.co", "INVESTIGACION", 1);
        notificationService.notifyFormatoAEvaluado(1L, "Titulo", "director@unicauca.edu.co",
                null, null, "FORMATO_A_ACEPTADO", null);
        notificationService.notifyFormatoAReintentado(1L, "Titulo", "director@unicauca.edu.co", 2);
        notificationService.sendGenericNotification("to@unicauca.edu.co", "Asunto", "Mensaje");
        notificationService.notifyEvaluatorAssignment(new EvaluatorAssignmentEvent());
        notificationService.notifyDepartmentHead(new AnteprojectSubmittedEvent());

        verify(emailService, never()).sendEmail(any());
    }

    @Test
    void absorbeErroresDelServicioDeCorreo() {
        when(notificationFactory.createFormatoASubmittedMessage(anyLong(), anyString(), anyString(), anyString(), anyInt()))
                .thenThrow(new RuntimeException("fallo"));
        when(emailService.isEmailAvailable()).thenReturn(true);

        notificationService.notifyFormatoAEnviado(1L, "Titulo", "director@unicauca.edu.co", "INVESTIGACION", 1);

        assertEquals("Notification Service: ACTIVO  | Email Service: SIMULADO ", notificationService.getServiceStatus());
    }

    @Test
    void informaEstadoInactivoCuandoNotificacionesEstanDeshabilitadas() {
        ReflectionTestUtils.setField(notificationService, "notificationsEnabled", false);
        when(emailService.isEmailAvailable()).thenReturn(false);

        assertTrue(notificationService.getServiceStatus().contains("INACTIVO"));
    }
}
