package com.descansoeterno.backend.integration;
public final class DocumentRulesTest {
 static int total=0;
 static void check(boolean expected,String type,String number,boolean company){total++;if(DocumentRules.valid(type,number,company)!=expected)throw new AssertionError(type+" caso "+total);}
 public static void main(String[] a){
  check(true,"DNI","01234567",false);check(false,"DNI","1234567",true);check(false,"DNI","00000000",true);check(false,"DNI","1234567A",true);
  check(true,"CE","012345678",true);check(false,"CE","01234567",false);check(true,"PASAPORTE","AB1234",false);check(false,"PASAPORTE","AB/123",true);check(false,"PASAPORTE","AB-123",true);
  check(true,"RUC","20552103816",true);check(false,"RUC","20552103816",false);check(false,"RUC","20123456789",true);check(false,"SIN_DOCUMENTO","",false);check(false,"SIN_DOCUMENTO","01234567",false);check(false,"OTRO","ABC-12",false);check(false,"DNI","",true);check(false,"", "12345678",false);check(false,"LEGADO","12345678",true);
  if(!"AB123".equals(DocumentRules.normalize(" ab123 ")))throw new AssertionError("Normalizacion");total++;
  System.out.println("PASS Java DocumentRules: "+total+" comprobaciones");
 }
}
