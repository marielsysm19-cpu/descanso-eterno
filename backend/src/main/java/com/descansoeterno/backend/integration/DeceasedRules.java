package com.descansoeterno.backend.integration;

import java.time.LocalDate;
import java.time.DateTimeException;
import java.util.List;
import java.util.regex.Pattern;

/** Reglas de dominio de HU02. Se invocan desde IntegrationApi, que es la API activa. */
final class DeceasedRules {
    static final List<String> RELATIONSHIPS = List.of(
            "Cónyuge", "Hijo/a", "Padre/madre", "Hermano/a",
            "Otro familiar", "Representante autorizado");

    private static final Pattern FULL_NAME = Pattern.compile(
            "[\\p{L}\\p{M}]+(?:[ .’'\\-][\\p{L}\\p{M}]+)*");

    private DeceasedRules() { }

    static String normalizeName(String raw) {
        if (raw == null) throw bad("Los nombres y apellidos son obligatorios");
        String value = raw.trim().replaceAll("\\s+", " ");
        if (value.isBlank() || value.length() > 150 || !FULL_NAME.matcher(value).matches()) {
            throw bad("Ingresa nombres y apellidos válidos (máximo 150 caracteres)");
        }
        long words = value.split("\\s+").length;
        if (words < 2) throw bad("Ingresa al menos un nombre y un apellido");
        return value;
    }

    static LocalDate validateDeathDate(LocalDate deathDate, LocalDate today,
                                       boolean isNew, LocalDate previousDeathDate) {
        if (deathDate == null) throw bad("La fecha de fallecimiento es obligatoria");
        if (deathDate.isAfter(today)) throw bad("La fecha de fallecimiento no puede ser futura");
        if (deathDate.getYear() < 1900
                && (isNew || !deathDate.equals(previousDeathDate))) {
            throw bad("La fecha de fallecimiento debe ser igual o posterior al 01/01/1900");
        }
        return deathDate;
    }

    static LocalDate validateBirthDate(LocalDate birthDate, LocalDate deathDate) {
        if (birthDate == null) return null;
        if (birthDate.getYear() < 1800) throw bad("La fecha de nacimiento debe ser igual o posterior al 01/01/1800");
        if (birthDate.isAfter(deathDate)) throw bad("La fecha de nacimiento no puede ser posterior al fallecimiento");
        return birthDate;
    }

    static String validateOptionalText(String value, String field, int max) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.length() > max) throw bad(field + " supera el máximo de " + max + " caracteres");
        return normalized;
    }

    static String validateRelationship(String relationship) {
        String normalized = relationship == null ? "" : relationship.trim();
        if (!normalized.isEmpty() && !RELATIONSHIPS.contains(normalized)) {
            throw bad("Parentesco o relación inválida");
        }
        return normalized;
    }

    static LocalDate parseOptionalDate(String value) {
        if (value == null || value.isBlank()) return null;
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw bad("Fecha de nacimiento inválida: utiliza AAAA-MM-DD");
        try { return LocalDate.parse(value); }
        catch (DateTimeException ex) { throw bad("La fecha de nacimiento no existe"); }
    }

    private static org.springframework.web.server.ResponseStatusException bad(String message) {
        return new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, message);
    }
}