package co.unicauca.auth.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordValidatorTest {

    private final PasswordValidator validator = new PasswordValidator();

    @Test
    void aceptaContrasenaConLongitudMayusculaDigitoYCaracterEspecial() {
        assertTrue(validator.isValid("Demo123!"));
        assertTrue(validator.isValid("Clave#Segura9"));
    }

    @Test
    void rechazaContrasenasQueIncumplenLaPolitica() {
        assertFalse(validator.isValid(null));
        assertFalse(validator.isValid("Dem1!"));
        assertFalse(validator.isValid("demo123!"));
        assertFalse(validator.isValid("Demo1234"));
        assertFalse(validator.isValid("Demooooo!"));
    }
}
