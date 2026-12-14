package cl.milsabores.api.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RunValidatorTest {

    @Test
    void acceptsValidRun() {
        assertTrue(RunValidator.isValid("123456785"));
    }

    @Test
    void rejectsInvalidRun() {
        assertFalse(RunValidator.isValid("123456789"));
    }

    @Test
    void rejectsEmptyRun() {
        assertFalse(RunValidator.isValid(""));
    }

    @Test
    void rejectsZeroRun() {
        assertFalse(RunValidator.isValid("000000000"));
    }

    @Test
    void acceptsVerificationK() {
        assertTrue(RunValidator.isValid("10000013K"));
    }
}