package com.descansoeterno.backend.integration;
import java.time.*;
import java.util.*;
public final class FuneralRulesTest {
 static int total;
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);total++;}
 static LocalDateTime h(int h,int m){return LocalDateTime.of(2026,12,10,h,m);}
 public static void main(String[] args){
  check(FuneralRules.country("PE"),"country PE");check(FuneralRules.country("CL"),"country CL");check(!FuneralRules.country("ZZ"),"invalid country");check(!FuneralRules.country(""),"missing country");
  LocalDate death=LocalDate.of(2026,12,1);check(FuneralRules.birthValid(null,death),"unknown birth");check(FuneralRules.birthValid(death,death),"same day birth and death");check(!FuneralRules.birthValid(death.plusDays(1),death),"birth after death");
  var start=h(9,0);var end=h(13,0);
  check(FuneralRules.planValid("GENERAL",start,end,null,null,"",null),"legacy general");
  check(FuneralRules.planValid("INTEGRAL",start,end,h(9,0),h(11,0),"Entierro",h(11,0)),"valid integral");
  check(!FuneralRules.planValid("INTEGRAL",start,end,h(9,0),h(11,0),"Entierro",h(10,0)),"burial before wake end");
  check(!FuneralRules.planValid("VELORIO",start,end,h(8,0),h(11,0),"",null),"wake before start");
  check(!FuneralRules.planValid("VELORIO",start,end,h(9,0),h(9,0),"",null),"zero duration wake");
  check(!FuneralRules.planValid("VELORIO",start,end,h(9,0),h(14,0),"",null),"wake exceeds reservation");
  check(!FuneralRules.planValid("VELORIO",start,end,h(9,0),null,"",null),"missing wake end");
  check(!FuneralRules.planValid("CREMACION",start,end,null,null,"Entierro",h(10,0)),"wrong disposition");
  check(!FuneralRules.planValid("ENTIERRO",start,end,null,null,"Entierro",h(13,0)),"disposition out of bounds");
  check(!FuneralRules.planValid("ENTIERRO",start,end,null,null,"Entierro",null),"missing disposition time");
  check(FuneralRules.planValid("CREMACION",start,end,null,null,"Cremación",h(10,0)),"valid cremation");
  var a=new FuneralRules.Interval(h(8,0),h(10,0));var b=new FuneralRules.Interval(h(11,0),h(12,0));var c=new FuneralRules.Interval(h(9,30),h(10,30));
  check(!FuneralRules.capacityAvailable(0,start,end,List.of()),"zero capacity");
  check(!FuneralRules.capacityAvailable(1,start,end,List.of(a)),"overlap");
  check(FuneralRules.capacityAvailable(1,h(10,0),end,List.of(a)),"adjacent intervals");
  check(FuneralRules.capacityAvailable(2,start,end,List.of(a,b)),"nonoverlapping existing slots");
  check(!FuneralRules.capacityAvailable(2,start,end,List.of(a,c)),"simultaneous overbooking");
  check(!FuneralRules.capacityAvailable(1,h(10,0),end,List.of(new FuneralRules.Interval(h(8,0),h(10,30)))),"buffer occupancy");
  check(FuneralRules.capacityAvailable(1,start,end,List.of()),"released slot");
  System.out.println("PASS FuneralRules: "+total+" comprobaciones");
 }
}
