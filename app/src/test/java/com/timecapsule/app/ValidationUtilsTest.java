package com.timecapsule.app;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

import com.timecapsule.app.utils.ValidationUtils;
import org.junit.Test;

public class ValidationUtilsTest {

    @Test
    public void validDisplayName_acceptsNormalNames_rejectsShort() {
        assertTrue(ValidationUtils.isValidDisplayName("Aarav"));
        assertFalse(ValidationUtils.isValidDisplayName("A"));
        assertFalse(ValidationUtils.isValidDisplayName(""));
    }

    @Test
    public void validPassword_enforcesMinLength6() {
        assertTrue(ValidationUtils.isValidPassword("secret123"));
        assertFalse(ValidationUtils.isValidPassword("12345"));
    }

    @Test
    public void validateMemoryInput_returnsNullForValidInput() {
        String err = ValidationUtils.validateMemoryInput(
                "Evening at Gorai",
                "Watching the fishing boats return as the sky turned amber.",
                "Gorai Beach",
                19.2421,
                72.7850,
                100
        );
        assertNull(err);
    }

    @Test
    public void validateMemoryInput_rejectsMissingCoordsOrBadRadius() {
        assertNotNull(ValidationUtils.validateMemoryInput(
                "Title", "Valid story text", "Gorai Beach", 0.0, 0.0, 100
        ));
        assertNotNull(ValidationUtils.validateMemoryInput(
                "Title", "Valid story text", "Gorai Beach", 19.24, 72.78, 10
        ));
    }
}
