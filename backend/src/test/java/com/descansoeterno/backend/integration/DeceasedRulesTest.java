package com.descansoeterno.backend.integration;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DeceasedRulesTest {
    private final LocalDate today = LocalDate.of(2026, 12, 3);

    @Test void acceptsNamesWithAccentsAndTwoParts() {
        assertEquals("María José Pérez Gómez", DeceasedRules.normalizeName("  María   José Pérez Gómez "));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.normalizeName("María"));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.normalizeName("Nombre123 Apellido"));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.normalizeName(" "));
    }

    @Test void validatesDeathDateAndKeepsUnchangedHistoricalDate() {
        assertEquals(LocalDate.of(1900, 1, 1), DeceasedRules.validateDeathDate(
                LocalDate.of(1900, 1, 1), today, true, null));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.validateDeathDate(
                LocalDate.of(1899, 12, 31), today, true, null));
        assertEquals(LocalDate.of(1899, 12, 31), DeceasedRules.validateDeathDate(
                LocalDate.of(1899, 12, 31), today, false, LocalDate.of(1899, 12, 31)));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.validateDeathDate(
                today.plusDays(1), today, true, null));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.validateDeathDate(null, today, true, null));
    }

    @Test void validatesOptionalBirthDateBoundaries() {
        LocalDate death = LocalDate.of(2020, 5, 10);
        assertNull(DeceasedRules.validateBirthDate(null, death));
        assertEquals(death.minusYears(130), DeceasedRules.validateBirthDate(death.minusYears(130), death));
        assertEquals(death, DeceasedRules.validateBirthDate(death, death));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.validateBirthDate(death.minusYears(130).minusDays(1), death));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.validateBirthDate(death.plusDays(1), death));
    }

    @Test void validatesRelationshipAndOptionalTextLimits() {
        assertEquals("Hijo/a", DeceasedRules.validateRelationship(" Hijo/a "));
        assertEquals("", DeceasedRules.validateRelationship(" "));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.validateRelationship("Amigo"));
        assertEquals("Hospital", DeceasedRules.validateOptionalText(" Hospital ", "Lugar", 250));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.validateOptionalText("x".repeat(251), "Lugar", 250));
    }
    @Test void validatesIdentityPartsAndPassportFormats() {
        assertEquals("De la Cruz", DeceasedRules.namePart(" De la Cruz "));
        assertEquals("A".repeat(40), DeceasedRules.namePart("A".repeat(40)));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.namePart("A".repeat(41)));
        assertThrows(ResponseStatusException.class, () -> DeceasedRules.namePart("Juan123"));
        assertTrue(DeceasedRules.validPassport("PASAPORTE", "VE", "012345678"));
        assertFalse(DeceasedRules.validPassport("PASAPORTE", "VE", "A12345678"));
        assertTrue(DeceasedRules.validPassport("PASAPORTE", "US", "A12345678"));
        assertFalse(DeceasedRules.validPassport("PASAPORTE", "US", "12A345678"));
        assertTrue(DeceasedRules.validPassport("PASAPORTE", "CO", "AS123456"));
        assertFalse(DeceasedRules.validPassport("PASAPORTE", "CO", "1234567"));
        assertTrue(DeceasedRules.validPassport("PASAPORTE", "FR", "12AB34567"));
        assertFalse(DeceasedRules.validPassport("PASAPORTE", "FR", "AB1234567"));
        assertTrue(DeceasedRules.validPassport("PASAPORTE", "VE", "12345678"));
    }
}