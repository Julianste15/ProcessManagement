package co.unicauca.notification.service;

import co.unicauca.notification.model.NotificationTemplate;
import co.unicauca.notification.repository.NotificationTemplateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TemplateServiceTest {

    @Mock
    private NotificationTemplateRepository templateRepository;

    @InjectMocks
    private TemplateService templateService;

    @Test
    void creaTresPlantillasPorDefectoCuandoNoExisten() {
        when(templateRepository.existsByTemplateType(anyString())).thenReturn(false);

        templateService.initDefaultTemplates();

        verify(templateRepository, times(3)).save(any(NotificationTemplate.class));
    }

    @Test
    void noDuplicaPlantillasExistentes() {
        when(templateRepository.existsByTemplateType(anyString())).thenReturn(true);

        templateService.initDefaultTemplates();

        verify(templateRepository, times(0)).save(any(NotificationTemplate.class));
    }

    @Test
    void usaPlantillasHardcodeadasComoFallbackCuandoNoHayEnBaseDeDatos() {
        when(templateRepository.findByTemplateType(anyString())).thenReturn(Optional.empty());

        String enviado = templateService.generateFormatoAEnviadoTemplate(
                5L, "Proyecto A", "director@unicauca.edu.co", "INVESTIGACION", 1);
        String aceptado = templateService.generateFormatoAEvaluadoTemplate(
                5L, "Proyecto A", "FORMATO_A_ACEPTADO", null);
        String rechazado = templateService.generateFormatoAEvaluadoTemplate(
                5L, "Proyecto A", "FORMATO_A_RECHAZADO", "Corregir objetivos");
        String reintento = templateService.generateFormatoAReintentadoTemplate(
                5L, "Proyecto A", "director@unicauca.edu.co", 2);

        assertTrue(enviado.contains("ID del Formato: 5"));
        assertTrue(aceptado.contains("APROBADO"));
        assertTrue(aceptado.contains("Sin observaciones"));
        assertTrue(rechazado.contains("RECHAZADO"));
        assertTrue(rechazado.contains("Corregir objetivos"));
        assertTrue(reintento.contains("Intento: 2"));
    }

    @Test
    void usaPlantillasPersistidasCuandoExisten() {
        NotificationTemplate template = new NotificationTemplate(
                "TIPO", "Nombre", "Asunto",
                "ID {formatoAId} | {titulo} | {directorEmail} | {modalidad} | {intento} | {estado} | {observaciones} | {fecha}",
                "Descripcion");
        when(templateRepository.findByTemplateType(anyString())).thenReturn(Optional.of(template));

        String enviado = templateService.generateFormatoAEnviadoTemplate(
                9L, "Proyecto B", "director@unicauca.edu.co", "PRACTICA_PROFESIONAL", 1);
        String evaluado = templateService.generateFormatoAEvaluadoTemplate(
                9L, "Proyecto B", "FORMATO_A_ACEPTADO", "Bien");
        String reintento = templateService.generateFormatoAReintentadoTemplate(
                9L, "Proyecto B", "director@unicauca.edu.co", 3);

        assertTrue(enviado.contains("ID 9") || enviado.contains("ID 9".replace("ID ", "")));
        assertTrue(enviado.contains("Proyecto B"));
        assertTrue(enviado.contains("PRACTICA_PROFESIONAL"));
        assertTrue(evaluado.contains("FORMATO_A_ACEPTADO"));
        assertTrue(evaluado.contains("Bien"));
        assertTrue(reintento.contains("Proyecto B"));
    }
}
