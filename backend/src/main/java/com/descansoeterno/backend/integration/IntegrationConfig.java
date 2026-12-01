package com.descansoeterno.backend.integration;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
@Configuration
public class IntegrationConfig {
 @Bean ApplicationRunner initialize(JdbcTemplate db,@Value("${DESCANSO_ADMIN_EMAIL:admin@descansoeterno.pe}") String email,@Value("${DESCANSO_ADMIN_PASSWORD:}") String password){return args->{
  if(db.queryForObject("select count(*) from users",Integer.class)==0){
   if(password.length()<12)throw new IllegalStateException("Define DESCANSO_ADMIN_PASSWORD (mínimo 12 caracteres) antes de iniciar.");
   db.update("insert into users(id,name,email,password_hash,role,active) values(?,?,?,?,?,true)","US-001","Administrador",email.toLowerCase(),IntegrationApi.hash(password),"Administrador");
  }
  db.update("insert into services(id,name,description,price,active,duration_minutes) values ('SV-001','Velación Serenidad','Sala privada y acompañamiento familiar.',2800,true,120),('SV-002','Cremación Integral','Cremación y ceremonia de despedida.',3600,true,120),('SV-003','Traslado Nacional','Coordinación y traslado terrestre.',1900,true,120) on conflict(id) do nothing");
 };}
}
