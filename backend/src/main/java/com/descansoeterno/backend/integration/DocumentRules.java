package com.descansoeterno.backend.integration;
import java.util.Locale;
import java.util.Set;
final class DocumentRules {
 static final Set<String> TYPES=Set.of("DNI","CE","PASAPORTE","RUC");
 static String normalize(String n){return n.trim().toUpperCase(Locale.ROOT);}
 static boolean valid(String t,String n,boolean company){
  if(n==null||t==null||!TYPES.contains(t))return false;
  return switch(t){
   case "DNI" -> n.matches("[0-9]{8}")&&!n.matches("0+");
   case "CE" -> n.matches("[0-9]{9}")&&!n.matches("0+");
   case "PASAPORTE" -> n.matches("[A-Z0-9]{1,20}")&&!n.matches("0+");
   case "RUC" -> company&&ruc(n);
   default -> false;
  };
 }
 static boolean ruc(String n){
  if(!n.matches("(?:10|15|16|17|20)[0-9]{9}"))return false;
  int[] weights={5,4,3,2,7,6,5,4,3,2};int sum=0;
  for(int i=0;i<10;i++)sum+=(n.charAt(i)-'0')*weights[i];
  return (11-sum%11)%10==n.charAt(10)-'0';
 }
}
