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

    static String namePart(String raw) {
        String value=raw==null?"":raw.trim().replaceAll("\\s+", " ");
        if(value.isBlank()||value.length()>40||!FULL_NAME.matcher(value).matches())throw bad("Nombre o apellido inválido (máximo 40 caracteres)");
        return value;
    }

    // Catalog of reference patterns; empty entries require manual document review.
    private static final java.util.Map<String,String> PASSPORT_FORMATS = java.util.Map.ofEntries(
            java.util.Map.entry("AD", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AE", ""),
            java.util.Map.entry("AF", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AG", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AI", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AL", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AM", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AO", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AQ", ""),
            java.util.Map.entry("AR", "[A-Z][A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AS", ""),
            java.util.Map.entry("AT", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AU", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("AW", ""),
            java.util.Map.entry("AX", ""),
            java.util.Map.entry("AZ", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BA", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BB", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BD", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BE", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BF", ""),
            java.util.Map.entry("BG", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BH", ""),
            java.util.Map.entry("BI", ""),
            java.util.Map.entry("BJ", ""),
            java.util.Map.entry("BL", ""),
            java.util.Map.entry("BM", ""),
            java.util.Map.entry("BN", ""),
            java.util.Map.entry("BO", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("BQ", ""),
            java.util.Map.entry("BR", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BS", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BT", ""),
            java.util.Map.entry("BV", ""),
            java.util.Map.entry("BW", ""),
            java.util.Map.entry("BY", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("BZ", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("CA", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][A-Z][A-Z]"),
            java.util.Map.entry("CC", ""),
            java.util.Map.entry("CD", ""),
            java.util.Map.entry("CF", ""),
            java.util.Map.entry("CG", ""),
            java.util.Map.entry("CH", "[A-Z][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("CI", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("CK", ""),
            java.util.Map.entry("CL", "[0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9K]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9K]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9K]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9K]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9K]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9K]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9K]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9K]"),
            java.util.Map.entry("CM", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("CN", "[GDSP][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[DSP]E[0-9][0-9][0-9][0-9][0-9][0-9][0-9]|E[A-HJ-NP-Z0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("CO", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("CR", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("CU", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("CV", ""),
            java.util.Map.entry("CW", ""),
            java.util.Map.entry("CX", ""),
            java.util.Map.entry("CY", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("CZ", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("DE", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[AB][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("DJ", ""),
            java.util.Map.entry("DK", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("DM", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("DO", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("DZ", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("EC", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("EE", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("EG", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("EH", ""),
            java.util.Map.entry("ER", ""),
            java.util.Map.entry("ES", "[A-Z0-9][A-Z0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("ET", "E[0-9][0-9][0-9][0-9][0-9][0-9]|E[0-9][0-9][0-9][0-9][0-9][0-9][0-9]|E[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|E[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("FI", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("FJ", "[0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("FK", ""),
            java.util.Map.entry("FM", ""),
            java.util.Map.entry("FO", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("FR", "[0-9][0-9][A-Z][A-Z][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GA", ""),
            java.util.Map.entry("GB", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GD", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GE", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][A-Z0-9]|[0-9][0-9][A-Z][A-Z][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GF", ""),
            java.util.Map.entry("GG", ""),
            java.util.Map.entry("GH", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GI", ""),
            java.util.Map.entry("GL", ""),
            java.util.Map.entry("GM", ""),
            java.util.Map.entry("GN", "[A-Z0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GP", ""),
            java.util.Map.entry("GQ", ""),
            java.util.Map.entry("GR", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GS", ""),
            java.util.Map.entry("GT", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("GU", ""),
            java.util.Map.entry("GW", ""),
            java.util.Map.entry("GY", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("HK", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][A-Z0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][A-Z0-9][A-Z0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][A-Z0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("HM", ""),
            java.util.Map.entry("HN", ""),
            java.util.Map.entry("HR", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("HT", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("HU", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("ID", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("IE", "[A-Z0-9][A-Z0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("IL", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("IM", ""),
            java.util.Map.entry("IN", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("IO", ""),
            java.util.Map.entry("IQ", ""),
            java.util.Map.entry("IR", ""),
            java.util.Map.entry("IS", "A[0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("IT", "[A-Z0-9][A-Z0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("JE", ""),
            java.util.Map.entry("JM", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("JO", ""),
            java.util.Map.entry("JP", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("KE", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("KG", ""),
            java.util.Map.entry("KH", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("KI", ""),
            java.util.Map.entry("KM", ""),
            java.util.Map.entry("KN", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("KP", ""),
            java.util.Map.entry("KR", "[MSROD][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[MSROD][0-9][0-9][0-9][A-Z][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("KW", ""),
            java.util.Map.entry("KY", ""),
            java.util.Map.entry("KZ", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("LA", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("LB", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("LC", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("LI", "[A-Z][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("LK", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("LR", ""),
            java.util.Map.entry("LS", ""),
            java.util.Map.entry("LT", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("LU", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("LV", "[A-Z0-9][A-Z0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("LY", ""),
            java.util.Map.entry("MA", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MC", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MD", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("ME", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MF", ""),
            java.util.Map.entry("MG", ""),
            java.util.Map.entry("MH", ""),
            java.util.Map.entry("MK", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("ML", ""),
            java.util.Map.entry("MM", ""),
            java.util.Map.entry("MN", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MO", ""),
            java.util.Map.entry("MP", ""),
            java.util.Map.entry("MQ", ""),
            java.util.Map.entry("MR", ""),
            java.util.Map.entry("MS", ""),
            java.util.Map.entry("MT", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MU", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MV", ""),
            java.util.Map.entry("MW", ""),
            java.util.Map.entry("MX", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MY", "[AHK][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("MZ", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("NA", ""),
            java.util.Map.entry("NC", ""),
            java.util.Map.entry("NE", ""),
            java.util.Map.entry("NF", ""),
            java.util.Map.entry("NG", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("NI", ""),
            java.util.Map.entry("NL", "[A-Z][A-Z][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][0-9]"),
            java.util.Map.entry("NO", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("NP", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("NR", ""),
            java.util.Map.entry("NU", ""),
            java.util.Map.entry("NZ", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("OM", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("PA", ""),
            java.util.Map.entry("PE", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("PF", ""),
            java.util.Map.entry("PG", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("PH", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][A-Z]"),
            java.util.Map.entry("PK", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("PL", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("PM", ""),
            java.util.Map.entry("PN", ""),
            java.util.Map.entry("PR", ""),
            java.util.Map.entry("PS", ""),
            java.util.Map.entry("PT", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("PW", ""),
            java.util.Map.entry("PY", "[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]|[A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9][A-Z0-9]"),
            java.util.Map.entry("QA", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("RE", ""),
            java.util.Map.entry("RO", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("RS", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("RU", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("RW", ""),
            java.util.Map.entry("SA", ""),
            java.util.Map.entry("SB", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SC", ""),
            java.util.Map.entry("SD", ""),
            java.util.Map.entry("SE", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SG", "[EK][0-9][0-9][0-9][0-9][0-9][0-9][0-9][A-Z]"),
            java.util.Map.entry("SH", ""),
            java.util.Map.entry("SI", "P[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SJ", ""),
            java.util.Map.entry("SK", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SL", ""),
            java.util.Map.entry("SM", "[0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SN", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SO", ""),
            java.util.Map.entry("SR", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SS", ""),
            java.util.Map.entry("ST", ""),
            java.util.Map.entry("SV", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("SX", ""),
            java.util.Map.entry("SY", ""),
            java.util.Map.entry("SZ", ""),
            java.util.Map.entry("TC", ""),
            java.util.Map.entry("TD", ""),
            java.util.Map.entry("TF", ""),
            java.util.Map.entry("TG", ""),
            java.util.Map.entry("TH", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TJ", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TK", ""),
            java.util.Map.entry("TL", ""),
            java.util.Map.entry("TM", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TN", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TO", "[0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TR", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TT", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TV", ""),
            java.util.Map.entry("TW", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("TZ", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("UA", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("UG", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("UM", ""),
            java.util.Map.entry("US", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("UY", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]|[A-Z][A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("UZ", ""),
            java.util.Map.entry("VA", ""),
            java.util.Map.entry("VC", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("VE", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("VG", ""),
            java.util.Map.entry("VI", ""),
            java.util.Map.entry("VN", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("VU", ""),
            java.util.Map.entry("WF", ""),
            java.util.Map.entry("WS", "T[0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("YE", "[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("YT", ""),
            java.util.Map.entry("ZA", "[A-Z][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("ZM", "[A-Z][A-Z][0-9][0-9][0-9][0-9][0-9][0-9]"),
            java.util.Map.entry("ZW", ""));
    static boolean validPassport(String type,String country,String number){
        if(!"PASAPORTE".equals(type))return true;
        if(number==null||country==null||!PASSPORT_FORMATS.containsKey(country)||number.matches("0+"))return false;
        String format=PASSPORT_FORMATS.get(country);
        return number.matches(format.isEmpty()?"[A-Z0-9]{1,20}":"(?:"+format+")");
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
        if (birthDate.isBefore(deathDate.minusYears(130))) throw bad("La edad al fallecimiento no puede superar 130 años");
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