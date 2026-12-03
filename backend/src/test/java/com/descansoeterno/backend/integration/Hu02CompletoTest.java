package com.descansoeterno.backend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("HU02 - Suite integral de pruebas de reglas")
class Hu02CompletoTest {

    private final LocalDate hoy = LocalDate.of(2026, 12, 3);

    private final LocalDate fallecimiento =
            LocalDate.of(2020, 5, 10);

    private void debeRechazar(Runnable operacion) {
        assertThrows(
                ResponseStatusException.class,
                operacion::run
        );
    }

    // ==========================================
    // 1. VALIDACIÓN DE NOMBRES Y APELLIDOS
    // ==========================================

    @Test
    @DisplayName("HU02-01: Aceptar nombre completo")
    void nombreCompletoValido() {
        assertEquals(
                "Juan Carlos Pérez López",
                DeceasedRules.normalizeName(
                        "Juan Carlos Pérez López"
                )
        );
    }

    @Test
    @DisplayName("HU02-02: Aceptar nombres con tildes")
    void nombreConTildes() {
        assertEquals(
                "María José Núñez Gómez",
                DeceasedRules.normalizeName(
                        "María José Núñez Gómez"
                )
        );
    }

    @Test
    @DisplayName("HU02-03: Normalizar espacios")
    void normalizarEspacios() {
        assertEquals(
                "Pedro Antonio García Ruiz",
                DeceasedRules.normalizeName(
                        "  Pedro   Antonio García Ruiz  "
                )
        );
    }

    @Test
    @DisplayName("HU02-04: Rechazar nombre vacío")
    void nombreVacio() {
        debeRechazar(
                () -> DeceasedRules.normalizeName("")
        );
    }

    @Test
    @DisplayName("HU02-05: Rechazar nombre nulo")
    void nombreNulo() {
        debeRechazar(
                () -> DeceasedRules.normalizeName(null)
        );
    }

    @Test
    @DisplayName("HU02-06: Rechazar nombre de una sola palabra")
    void nombreUnaPalabra() {
        debeRechazar(
                () -> DeceasedRules.normalizeName("María")
        );
    }

    @Test
    @DisplayName("HU02-07: Rechazar caracteres numéricos")
    void nombreConNumeros() {
        debeRechazar(
                () -> DeceasedRules.normalizeName(
                        "Juan123 Pérez"
                )
        );
    }

    @Test
    @DisplayName("HU02-08: Rechazar nombre superior a 150 caracteres")
    void nombreDemasiadoLargo() {
        debeRechazar(
                () -> DeceasedRules.normalizeName(
                        "A".repeat(151)
                )
        );
    }

    // ==========================================
    // 2. FECHA DE FALLECIMIENTO
    // ==========================================

    @Test
    @DisplayName("HU02-09: Aceptar fecha de fallecimiento válida")
    void fallecimientoValido() {
        assertEquals(
                fallecimiento,
                DeceasedRules.validateDeathDate(
                        fallecimiento,
                        hoy,
                        true,
                        null
                )
        );
    }

    @Test
    @DisplayName("HU02-10: Aceptar fecha límite del año 1900")
    void fallecimientoLimite1900() {
        LocalDate fecha = LocalDate.of(1900, 1, 1);

        assertEquals(
                fecha,
                DeceasedRules.validateDeathDate(
                        fecha,
                        hoy,
                        true,
                        null
                )
        );
    }

    @Test
    @DisplayName("HU02-11: Rechazar fallecimiento anterior a 1900")
    void fallecimientoAntesDe1900() {
        LocalDate fecha = LocalDate.of(1899, 12, 31);

        debeRechazar(
                () -> DeceasedRules.validateDeathDate(
                        fecha,
                        hoy,
                        true,
                        null
                )
        );
    }

    @Test
    @DisplayName("HU02-12: Rechazar fecha futura")
    void fallecimientoFuturo() {
        debeRechazar(
                () -> DeceasedRules.validateDeathDate(
                        hoy.plusDays(1),
                        hoy,
                        true,
                        null
                )
        );
    }

    @Test
    @DisplayName("HU02-13: Rechazar fecha de fallecimiento nula")
    void fallecimientoNulo() {
        debeRechazar(
                () -> DeceasedRules.validateDeathDate(
                        null,
                        hoy,
                        true,
                        null
                )
        );
    }

    @Test
    @DisplayName("HU02-14: Permitir conservar fecha histórica sin modificar")
    void conservarFechaHistorica() {
        LocalDate historica = LocalDate.of(1890, 4, 15);

        assertEquals(
                historica,
                DeceasedRules.validateDeathDate(
                        historica,
                        hoy,
                        false,
                        historica
                )
        );
    }

    @Test
    @DisplayName("HU02-15: Rechazar modificación a fecha histórica")
    void modificarFechaHistorica() {
        LocalDate anterior = LocalDate.of(1920, 4, 15);
        LocalDate nueva = LocalDate.of(1890, 4, 15);

        debeRechazar(
                () -> DeceasedRules.validateDeathDate(
                        nueva,
                        hoy,
                        false,
                        anterior
                )
        );
    }

    // ==========================================
    // 3. FECHA DE NACIMIENTO
    // ==========================================

    @Test
    @DisplayName("HU02-16: Aceptar fecha de nacimiento válida")
    void nacimientoValido() {
        LocalDate nacimiento = LocalDate.of(1980, 6, 15);

        assertEquals(
                nacimiento,
                DeceasedRules.validateBirthDate(
                        nacimiento,
                        fallecimiento
                )
        );
    }

    @Test
    @DisplayName("HU02-17: Permitir fecha de nacimiento opcional")
    void nacimientoOpcional() {
        assertNull(
                DeceasedRules.validateBirthDate(
                        null,
                        fallecimiento
                )
        );
    }

    @Test
    @DisplayName("HU02-18: Aceptar fecha límite de 130 años")
    void nacimientoLimite130() {
        LocalDate nacimiento = fallecimiento.minusYears(130);

        assertEquals(
                nacimiento,
                DeceasedRules.validateBirthDate(
                        nacimiento,
                        fallecimiento
                )
        );
    }

    @Test
    @DisplayName("HU02-19: Rechazar nacimiento anterior al límite de 130 años")
    void nacimientoAntesDelLimite130() {
        debeRechazar(
                () -> DeceasedRules.validateBirthDate(
                        fallecimiento.minusYears(130).minusDays(1),
                        fallecimiento
                )
        );
    }

    @Test
    @DisplayName("HU02-20: Rechazar nacimiento posterior al fallecimiento")
    void nacimientoPosteriorAlFallecimiento() {
        debeRechazar(
                () -> DeceasedRules.validateBirthDate(
                        fallecimiento.plusDays(1),
                        fallecimiento
                )
        );
    }

    // ==========================================
    // 4. PARSEO DE FECHAS
    // ==========================================

    @Test
    @DisplayName("HU02-21: Aceptar fecha con formato AAAA-MM-DD")
    void fechaFormatoCorrecto() {
        assertEquals(
                LocalDate.of(2000, 1, 15),
                DeceasedRules.parseOptionalDate("2000-01-15")
        );
    }

    @Test
    @DisplayName("HU02-22: Permitir fecha opcional vacía")
    void fechaOpcionalVacia() {
        assertNull(
                DeceasedRules.parseOptionalDate("")
        );
    }

    @Test
    @DisplayName("HU02-23: Rechazar fecha con formato incorrecto")
    void fechaFormatoIncorrecto() {
        debeRechazar(
                () -> DeceasedRules.parseOptionalDate(
                        "15/01/2000"
                )
        );
    }

    // ==========================================
    // 5. PARENTESCO Y RELACIÓN
    // ==========================================

    @Test
    @DisplayName("HU02-24: Aceptar parentesco del catálogo")
    void parentescoValido() {
        assertEquals(
                "Hijo/a",
                DeceasedRules.validateRelationship("Hijo/a")
        );
    }

    // ==========================================
    // 6. LÍMITES DE TEXTO
    // ==========================================

    @Test
    @DisplayName("HU02-25: Validar límite de texto y rechazar parentesco inválido")
    void limitesYParentesco() {

        // Lugar dentro del límite.
        assertEquals(
                "Hospital Regional",
                DeceasedRules.validateOptionalText(
                        "Hospital Regional",
                        "Lugar de fallecimiento",
                        250
                )
        );

        // Lugar exactamente en el límite.
        assertEquals(
                250,
                DeceasedRules.validateOptionalText(
                        "A".repeat(250),
                        "Lugar de fallecimiento",
                        250
                ).length()
        );

        // Lugar por encima del límite.
        debeRechazar(
                () -> DeceasedRules.validateOptionalText(
                        "A".repeat(251),
                        "Lugar de fallecimiento",
                        250
                )
        );

        // Referencia del certificado dentro del límite.
        assertEquals(
                80,
                DeceasedRules.validateOptionalText(
                        "C".repeat(80),
                        "Referencia del certificado",
                        80
                ).length()
        );

        // Referencia por encima del límite.
        debeRechazar(
                () -> DeceasedRules.validateOptionalText(
                        "C".repeat(81),
                        "Referencia del certificado",
                        80
                )
        );

        // Parentesco vacío permitido por la regla actual.
        assertEquals(
                "",
                DeceasedRules.validateRelationship("")
        );

        // Parentesco fuera del catálogo.
        debeRechazar(
                () -> DeceasedRules.validateRelationship(
                        "Amigo"
                )
        );
    }
}
