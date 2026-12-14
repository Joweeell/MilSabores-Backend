package cl.milsabores.api.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocationValidatorTest {

    @Test
    void acceptsValidLocation() {
        assertTrue(LocationValidator.isValid(
            "Metropolitana", "La Florida"));
    }

    @Test
    void rejectsIncorrectLocation() {
        assertFalse(LocationValidator.isValid(
            "Metropolitana", "Valdivia"));
    }

    @Test
    void rejectsUnknownRegion() {
        assertFalse(LocationValidator.isValid(
            "Region inexistente", "Santiago"));
    }

    @Test
    void acceptsCaseInsensitiveLocation() {
        assertTrue(LocationValidator.isValid(
            "metropolitana", "la florida"));
    }

    @Test
    void acceptsTrimmedLocation() {
        assertTrue(LocationValidator.isValid(
            " Metropolitana ", " La Florida "));
    }

    @Test
    void rejectsNullRegion() {
        assertFalse(LocationValidator.isValid(null, "Santiago"));
    }

    @Test
    void rejectsNullCommune() {
        assertFalse(LocationValidator.isValid("Metropolitana", null));
    }
}