package com.medvet.shared.validation;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;

class RealEmailValidatorTest {

    private RealEmailValidator validator;
    private ConstraintValidatorContext context;

    @BeforeEach
    void setUp() {
        validator = new RealEmailValidator();
        context = Mockito.mock(ConstraintValidatorContext.class);
    }

    @Test
    void isValid_ShouldReturnTrue_WhenEmailIsNull() {
        assertTrue(validator.isValid(null, context));
    }

    @Test
    void isValid_ShouldReturnTrue_WhenEmailIsEmpty() {
        assertTrue(validator.isValid("", context));
        assertTrue(validator.isValid("   ", context));
    }

    @Test
    void isValid_ShouldReturnTrue_WhenEmailIsValidFormat() {
        assertTrue(validator.isValid("test@example.com", context));
        assertTrue(validator.isValid("student.name@subdomain.univ.edu", context));
        assertTrue(validator.isValid("user+tag@domain.co", context));
    }

    @Test
    void isValid_ShouldReturnFalse_WhenEmailIsInvalidFormat() {
        assertFalse(validator.isValid("plainaddress", context));
        assertFalse(validator.isValid("@no-local-part.com", context));
        assertFalse(validator.isValid("outer space@domain.com", context));
        assertFalse(validator.isValid("test@domain..com", context));
        assertFalse(validator.isValid("test@domain", context));
    }
}
