package com.descansoeterno.backend.integration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import java.util.*;
class BusinessRulesTest {
 @Test void mandatoryDocuments(){assertTrue(DocumentRules.valid("DNI","01234567",true));assertFalse(DocumentRules.valid("DNI","1234",true));assertTrue(DocumentRules.valid("CE","012345678",true));assertTrue(DocumentRules.valid("PASAPORTE","AB123",true));assertFalse(DocumentRules.valid("SIN_DOCUMENTO","",true));assertFalse(DocumentRules.valid("OTRO","ABC",true));assertFalse(DocumentRules.valid("RUC","20552103816",false));}
 @Test void passportCountry(){assertTrue(FuneralRules.country("PE"));assertFalse(FuneralRules.country("ZZ"));}
 @Test void birthBeforeDeath(){var d=LocalDate.of(2026,12,1);assertTrue(FuneralRules.birthValid(d,d));assertFalse(FuneralRules.birthValid(d.plusDays(1),d));}
 @Test void funeralSequence(){var start=LocalDateTime.of(2026,12,1,9,0);var end=start.plusHours(5);assertTrue(FuneralRules.planValid("INTEGRAL",start,end,start,start.plusHours(2),"Entierro",start.plusHours(3)));assertFalse(FuneralRules.planValid("INTEGRAL",start,end,start,start.plusHours(2),"Entierro",start.plusHours(1)));assertFalse(FuneralRules.planValid("VELORIO",start,end,start,start,"",null));}
 @Test void sharedCapacity(){var start=LocalDateTime.of(2026,12,1,9,0);var end=start.plusHours(4);var a=new FuneralRules.Interval(start,start.plusHours(2));var b=new FuneralRules.Interval(start.plusHours(2),end);assertFalse(FuneralRules.capacityAvailable(1,start,end,List.of(a)));assertTrue(FuneralRules.capacityAvailable(2,start,end,List.of(a,b)));assertFalse(FuneralRules.capacityAvailable(2,start,end,List.of(a,a)));assertTrue(FuneralRules.capacityAvailable(1,start.plusHours(2),end,List.of(a)));}
}
