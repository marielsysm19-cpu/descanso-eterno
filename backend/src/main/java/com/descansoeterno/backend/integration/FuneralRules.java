package com.descansoeterno.backend.integration;
import java.time.*;
import java.util.*;
final class FuneralRules {
 static final Set<String> COUNTRIES=Set.of(Locale.getISOCountries());
 static boolean country(String code){return COUNTRIES.contains(code);}
 static boolean birthValid(LocalDate birth,LocalDate death){return birth==null||birth.getYear()>=1800&&!birth.isAfter(death);}
 static boolean planValid(String kind,LocalDateTime start,LocalDateTime end,LocalDateTime wakeStart,LocalDateTime wakeEnd,String disposition,LocalDateTime dispositionAt){
  if(!Set.of("GENERAL","VELORIO","ENTIERRO","CREMACION","INTEGRAL").contains(kind))return false;
  if((wakeStart==null)!=(wakeEnd==null))return false;
  if(wakeStart!=null&&(wakeStart.isBefore(start)||!wakeEnd.isAfter(wakeStart)||wakeEnd.isAfter(end)))return false;
  if(!Set.of("","Entierro","Cremación").contains(disposition)||disposition.isEmpty()!=(dispositionAt==null))return false;
  if(dispositionAt!=null&&(dispositionAt.isBefore(start)||!dispositionAt.isBefore(end)||wakeEnd!=null&&dispositionAt.isBefore(wakeEnd)))return false;
  return switch(kind){case "VELORIO"->wakeStart!=null;case "ENTIERRO"->disposition.equals("Entierro");case "CREMACION"->disposition.equals("Cremación");case "INTEGRAL"->wakeStart!=null&&dispositionAt!=null;default->true;};
 }
 record Interval(LocalDateTime start,LocalDateTime end){}
 static boolean capacityAvailable(int capacity,LocalDateTime start,LocalDateTime end,List<Interval> intervals){
  if(capacity<=0||!end.isAfter(start))return false;
  TreeMap<LocalDateTime,Integer> changes=new TreeMap<>();
  for(Interval v:intervals){LocalDateTime a=v.start().isAfter(start)?v.start():start,b=v.end().isBefore(end)?v.end():end;if(a.isBefore(b)){changes.merge(a,1,Integer::sum);changes.merge(b,-1,Integer::sum);}}
  int concurrent=1;for(int change:changes.values()){concurrent+=change;if(concurrent>capacity)return false;}return true;
 }
}
