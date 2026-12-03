package com.descansoeterno.backend.integration;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class IntegrationApi {
 private final JdbcTemplate db;
 private static final ZoneId Z=ZoneId.of("America/Lima");
 private static final List<String> STATES=List.of("Por confirmar","En preparación","En ceremonia","Finalizado");
 private static final List<String> PICK=List.of("Solicitado","Programado","En traslado","Completado");
 public IntegrationApi(JdbcTemplate db){this.db=db;}
 static void require(boolean b,String m){if(!b)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
 static void deny(boolean b){if(!b)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Acceso no autorizado");}
 static String id(String p){return p+"-"+UUID.randomUUID().toString().replace("-","").substring(0,12).toUpperCase();}
 static String requestId(Map<String,Object> p,String prefix){
  if(!p.containsKey("requestId"))return id(prefix); // Compatibilidad con clientes anteriores.
  String token=str(p,"requestId",16,true);
  require(token.matches("[0-9a-f]{16}"),"Identificador de solicitud inválido");
  return prefix+"-"+token.toUpperCase(Locale.ROOT);
 }
 static LocalDate today(){return LocalDate.now(Z);}
 static LocalDateTime now(){return LocalDateTime.now(Z);}
 static String str(Map<String,Object> p,String k,int max,boolean required){Object v=p.get(k); if(v==null)v="";require(v instanceof String,k+": texto inválido");String s=v.toString().trim();require(s.length()<=max&&(!required||!s.isBlank()),k+": campo inválido");return s;}
 static String req(Map<String,Object> p,String k){return str(p,k,150,true);}
 static String choice(Map<String,Object> p,String k,String... values){String s=req(p,k);require(Arrays.asList(values).contains(s),k+": valor inválido");return s;}
 static String email(Map<String,Object> p){String e=req(p,"email").toLowerCase(Locale.ROOT);require(e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"),"Correo inválido");return e;}
 static String phone(Map<String,Object> p){String v=str(p,"phone",20,true);require(v.matches("\\+[1-9][0-9]{7,14}"),"Teléfono internacional inválido");return v;}
 record Identity(String type,String number,String country){}
 static void personName(String name,String previous){
  require(name.equals(previous)||(name.matches("[\\p{L}\\p{M} .’'\\-]+")&&name.codePoints().filter(Character::isLetter).count()>=2),"Nombre inválido: utiliza letras y signos propios de un nombre");
 }
 Identity identity(Map<String,Object> p,Map<String,Object> old,boolean company){
  String number=DocumentRules.normalize(str(p,"document",20,true));
  String type=str(p,"documentType",20,true);
  require(DocumentRules.valid(type,number,company),"Documento inválido para el tipo seleccionado");
  if(!number.isEmpty()){String table=company?"clients":"deceased";Integer duplicates=db.queryForObject("select count(*) from "+table+" where document_type='LEGADO' and upper(document)=? and id<>?",Integer.class,number,value(old,"id"));if(duplicates!=null&&duplicates>0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Documento anterior sin clasificar: revisa el registro existente");}
  String country=str(p,"documentCountry",2,false).toUpperCase(Locale.ROOT);
  require(!type.equals("PASAPORTE")||FuneralRules.country(country),"Selecciona el país emisor del pasaporte");
  require(type.equals("PASAPORTE")||country.isEmpty(),"País emisor solo para pasaporte");
  if(type.equals("PASAPORTE")){String table=company?"clients":"deceased";Integer unknown=db.queryForObject("select count(*) from "+table+" where document_type='PASAPORTE' and document_country='' and upper(document)=? and id<>?",Integer.class,number,value(old,"id"));require(unknown==0,"Pasaporte anterior sin país: verifica antes de duplicar");}
  return new Identity(type,number,country);
 }
 @PostMapping("/documents/lookup") public Map<String,Object> lookup(@RequestBody Map<String,Object> p,HttpServletRequest r){
  Map<String,Object> u=user(r);boolean deceased="deceased".equals(p.get("scope"));allowed(u,deceased?"deceased":"clients");
  String type=str(p,"documentType",20,true),number=DocumentRules.normalize(str(p,"document",20,true));
  require((deceased?List.of("DNI","CE"):List.of("DNI","CE","RUC")).contains(type)&&DocumentRules.valid(type,number,true),"Documento inválido o consulta no disponible");
  HttpSession session=r.getSession(false);
  String evidenceKey="deceasedLookup:"+type+":"+number;
  if(deceased){Object previousKey=session.getAttribute("deceasedLookupKey");if(previousKey instanceof String key)session.removeAttribute(key);session.setAttribute("deceasedLookupKey",evidenceKey);}
  String token=System.getenv("FACTILIZA_TOKEN");
  if(token==null||token.isBlank()){
   if(deceased)session.setAttribute(evidenceKey,new DeceasedEvidence("NO_DISPONIBLE","","",System.currentTimeMillis()));
   throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Consulta externa no configurada; registra los datos manualmente");
  }
  synchronized(session){long now=System.currentTimeMillis();Object last=session.getAttribute("documentLookupAt");if(last instanceof Long previous&&now-previous<1500)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Espera un momento antes de consultar nuevamente");session.setAttribute("documentLookupAt",now);}
  String endpoint=switch(type){case "DNI"->"dni";case "CE"->"cee";default->"ruc";};
  try{
   var request=java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.factiliza.com/v1/"+endpoint+"/info/"+number)).timeout(java.time.Duration.ofSeconds(8)).header("Authorization","Bearer "+token.trim()).header("Accept","application/json").GET().build();
   var response=java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(4)).build().send(request,java.net.http.HttpResponse.BodyHandlers.ofString());
   if(response.statusCode()==404||(!deceased&&response.statusCode()==400))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Consulta sin resultado; verifica el documento o registra manualmente");
   if(response.statusCode()!=200)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Consulta externa no disponible; registra manualmente");
   var root=new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.body());var data=root.path("data");
   if(root.path("status").asInt()!=200||!number.equals(data.path("numero").asText("")))throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Respuesta de consulta no verificable; registra manualmente");
   String name=type.equals("RUC")?data.path("nombre_o_razon_social").asText(""):String.join(" ",data.path("nombres").asText(""),data.path("apellido_paterno").asText(""),data.path("apellido_materno").asText("")).trim().replaceAll("\\s+"," ");
   if(name.isBlank()||name.length()>150)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Nombre no disponible; registra manualmente");
   if(deceased){
    String first=data.path("nombres").asText("").trim().split("\\s+")[0];
    String surname=data.path("apellido_paterno").asText("").trim();
    if(surname.isBlank())surname=data.path("apellido_materno").asText("").trim();
    try{first=DeceasedRules.namePart(first);surname=DeceasedRules.namePart(surname);}catch(ResponseStatusException ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"La entidad no proporcionó nombres utilizables");}
    session.setAttribute(evidenceKey,new DeceasedEvidence("VERIFICADO",first,surname,System.currentTimeMillis()));
    return Map.of("name",name,"firstName",first,"firstSurname",surname);
   }
   return Map.of("name",name);
  }catch(ResponseStatusException ex){if(deceased){String status=ex.getStatusCode().value()==404?"NO_ENCONTRADO":"NO_DISPONIBLE";session.setAttribute(evidenceKey,new DeceasedEvidence(status,"","",System.currentTimeMillis()));}throw ex;}catch(InterruptedException ex){Thread.currentThread().interrupt();if(deceased)session.setAttribute(evidenceKey,new DeceasedEvidence("NO_DISPONIBLE","","",System.currentTimeMillis()));throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Consulta interrumpida; registra manualmente");}catch(Exception ex){if(deceased)session.setAttribute(evidenceKey,new DeceasedEvidence("NO_DISPONIBLE","","",System.currentTimeMillis()));throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Consulta externa no disponible; registra manualmente");}
 }
 record DeceasedEvidence(String status,String first,String surname,long at){}
 void checkDeceasedEvidence(Map<String,Object> p,Map<String,Object> old,HttpServletRequest r){
  String type=str(p,"documentType",20,true),num=DocumentRules.normalize(str(p,"document",20,true)),country=str(p,"documentCountry",2,false).toUpperCase(Locale.ROOT);
  String first=DeceasedRules.namePart(str(p,"firstName",40,true)),surname=DeceasedRules.namePart(str(p,"firstSurname",40,true));
  String status=choice(p,"identityStatus","VERIFICADO","NO_ENCONTRADO","NO_DISPONIBLE","PASAPORTE_MANUAL","LEGADO");
  boolean same=type.equals(value(old,"document_type"))&&num.equalsIgnoreCase(value(old,"document"))&&country.equals(value(old,"document_country"));
  String previous=value(old,"identity_status");
  if(same&&previous.equals("VERIFICADO")){
   require(status.equals("VERIFICADO"),"No se puede retirar una identidad verificada");
   require(first.equals(value(old,"first_name"))&&surname.equals(value(old,"first_surname")),"Nombre y apellido verificados no se pueden modificar");return;
  }
  if(same&&status.equals(previous)&&!status.equals("VERIFICADO"))return;
  if(type.equals("PASAPORTE")){require(status.equals("PASAPORTE_MANUAL"),"Pasaporte requiere registro manual");return;}
  Object result=r.getSession(false).getAttribute("deceasedLookup:"+type+":"+num);
  require(result instanceof DeceasedEvidence,"Consulta primero el documento");
  DeceasedEvidence evidence=(DeceasedEvidence)result;
  require(System.currentTimeMillis()-evidence.at()<900000&&status.equals(evidence.status()),"Consulta vencida o estado de identidad inválido; vuelve a consultar");
  if(status.equals("VERIFICADO"))require(first.equals(evidence.first())&&surname.equals(evidence.surname()),"Los nombres deben coincidir con la entidad");
 }
 static BigDecimal amount(Map<String,Object> p,String k){try{BigDecimal n=new BigDecimal(String.valueOf(p.get(k))).setScale(2,RoundingMode.UNNECESSARY);require(n.signum()>0&&n.compareTo(new BigDecimal("99999999.99"))<=0,"Monto fuera de rango");return n;}catch(ArithmeticException|NumberFormatException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Monto inválido");}}
 static LocalDate date(Map<String,Object> p,String k){try{String v=req(p,k);require(v.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"),"Fecha inválida: año de cuatro dígitos");return LocalDate.parse(v);}catch(DateTimeException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fecha inválida");}}
 static LocalDate optionalDate(Map<String,Object> p,String k){return str(p,k,10,false).isEmpty()?null:date(p,k);}
 static LocalDateTime optionalDateTime(Map<String,Object> p,String k){String v=str(p,k,16,false);if(v.isEmpty())return null;require(v.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}"),"Fecha y hora inválidas: "+k);try{return LocalDateTime.parse(v);}catch(DateTimeException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fecha y hora inválidas: "+k);}}
 static LocalTime time(Map<String,Object> p){try{String v=req(p,"time");require(v.matches("[0-9]{2}:[0-9]{2}"),"Hora debe usar HH:mm");return LocalTime.parse(v);}catch(DateTimeException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Hora inválida");}}
 static boolean active(Map<String,Object> p){require(p.get("active") instanceof Boolean,"Disponibilidad inválida");return Boolean.TRUE.equals(p.get("active"));}
 static int duration(Map<String,Object> p,int fallback){if(!p.containsKey("durationMinutes"))return fallback;try{int d=new BigDecimal(String.valueOf(p.get("durationMinutes"))).intValueExact();require(d>=15&&d<=10080,"Duración: 15 a 10080 minutos");return d;}catch(NumberFormatException|ArithmeticException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Duración inválida");}}
 // DESCANSO_MAPAS_V3: coordenadas opcionales y coherentes con la dirección.
 static BigDecimal coordinate(Object value,int limit){
   if(value==null || "".equals(value))return null;
   require(value instanceof Number || value instanceof String,"Coordenada inválida");
   try{BigDecimal n=new BigDecimal(value.toString());require(n.abs().compareTo(BigDecimal.valueOf(limit))<=0,"Coordenada fuera de rango");return n.setScale(6,RoundingMode.UNNECESSARY);}catch(ArithmeticException|NumberFormatException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Coordenada inválida: máximo 6 decimales");}
 }
 static BigDecimal[] coordinates(Map<String,Object> p,Map<String,Object> old,String address,String oldAddress,String latKey,String lonKey,String latColumn,String lonColumn){
   Object rawLat=p.get(latKey),rawLon=p.get(lonKey);
   if(!p.containsKey(latKey)&&!p.containsKey(lonKey)&&address.equals(oldAddress)){rawLat=old.get(latColumn);rawLon=old.get(lonColumn);}
   BigDecimal lat=coordinate(rawLat,90),lon=coordinate(rawLon,180);require((lat==null)==(lon==null),"Completa latitud y longitud juntas");return new BigDecimal[]{lat,lon};
 }
 static String hash(String pw){byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);return encode(salt)+":"+derive(pw,salt);}
 static String encode(byte[] b){return HexFormat.of().formatHex(b);}
 static String derive(String p,byte[] salt){try{return encode(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(p.toCharArray(),salt,210000,256)).getEncoded());}catch(Exception e){throw new IllegalStateException(e);}}
 static boolean verify(String p,String h){if(h==null||!h.contains(":"))return false;String[] a=h.split(":",2);try{return MessageDigest.isEqual(derive(p,HexFormat.of().parseHex(a[0])).getBytes(java.nio.charset.StandardCharsets.UTF_8),a[1].getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(IllegalArgumentException e){return false;}}
 Map<String,Object> row(String sql,Object... a){List<Map<String,Object>> r=db.queryForList(sql,a);return r.isEmpty()?null:r.get(0);}
 Map<String,Object> ref(String table,String id){Map<String,Object> r=row("select * from "+table+" where id=?",id);require(r!=null,"Registro inexistente: "+id);return r;}
 String value(Map<String,Object> r,String k){return Objects.toString(r.get(k),"");}
 String role(Map<String,Object> u){return value(u,"role");}
 String actor(Map<String,Object> u){return value(u,"name");}
 Map<String,Object> user(HttpServletRequest r){HttpSession s=r.getSession(false);if(s==null||s.getAttribute("uid")==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Inicia sesión");Map<String,Object> u=row("select id,name,email,role,active from users where id=? and active",s.getAttribute("uid"));if(u==null){s.invalidate();throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Cuenta inactiva");}return u;}
 void allowed(Map<String,Object> u,String module){String r=role(u);deny(r.equals("Administrador")||(r.equals("Atención")&&List.of("clients","deceased","reservations","payments","pickups","requests").contains(module))||(r.equals("Operaciones")&&List.of("services","pickups","status").contains(module)));}
 // Serialize changes across server instances to avoid concurrent double payments / overlaps.
 void lock(){db.queryForList("select pg_advisory_xact_lock(20261016)");}
 @PostMapping("/login") public Map<String,Object> login(@RequestBody Map<String,Object> p,HttpServletRequest r){String e=email(p),pw=str(p,"password",128,true);Map<String,Object> u=row("select * from users where lower(email)=? and active",e);if(u==null||!verify(pw,value(u,"password_hash")))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Credenciales incorrectas");HttpSession old=r.getSession(false);if(old!=null)old.invalidate();r.getSession(true).setAttribute("uid",u.get("id"));return state(r);}
 @PostMapping("/logout") public Map<String,Object> logout(HttpServletRequest r){HttpSession s=r.getSession(false);if(s!=null)s.invalidate();return Map.of("ok",true);}
 @GetMapping("/state") public Map<String,Object> state(HttpServletRequest r){Map<String,Object> u=user(r);boolean op=role(u).equals("Operaciones");Map<String,Object> d=new LinkedHashMap<>();
  d.put("clients",db.queryForList(op?"select id,name from clients order by created,id":"select id,name,document,document_type as \"documentType\",document_country as \"documentCountry\",phone,email,address,service_id as \"serviceId\",source,contact_method as \"contactMethod\",funnel_stage as \"funnelStage\",created::text as created,coalesce(photo,'') photo,latitude,longitude from clients order by created,id"));
  d.put("deceased",db.queryForList(op?"select id,name,client_id as \"clientId\" from deceased":"select id,name,document,document_type as \"documentType\",document_country as \"documentCountry\",death_date::text as \"deathDate\",birth_date::text as \"birthDate\",death_place as \"deathPlace\",first_name as \"firstName\",first_surname as \"firstSurname\",gender,identity_status as \"identityStatus\",death_latitude as \"deathLatitude\",death_longitude as \"deathLongitude\",relationship,certificate_reference as \"certificateReference\",client_id as \"clientId\" from deceased"));
  d.put("resources",db.queryForList("select id,name,kind,capacity,buffer_minutes as \"bufferMinutes\",active,case when kind='CONSUMIBLE' then capacity-(select count(*) from reservation_resources rr join reservations r on r.id=rr.reservation_id where rr.resource_id=resources.id and r.status<>'Cancelada') else null end as available from resources order by name"));
 List<Map<String,Object>> services=db.queryForList("select id,name,description,price,active,duration_minutes as \"durationMinutes\",service_kind as \"serviceKind\" from services order by name");
 for(Map<String,Object> svc:services)svc.put("resourceIds",db.queryForList("select resource_id from service_resources where service_id=? order by resource_id",String.class,svc.get("id")));d.put("services",services);
  List<Map<String,Object>> rs=db.queryForList("select id,client_id as \"clientId\",deceased_id as \"deceasedId\",service_id as \"serviceId\",reservation_date::text as date,to_char(reservation_time,'HH24:MI') as time,status,duration_minutes as \"durationMinutes\",service_kind as \"serviceKind\",to_char(wake_start,'YYYY-MM-DD\"T\"HH24:MI') as \"wakeStart\",to_char(wake_end,'YYYY-MM-DD\"T\"HH24:MI') as \"wakeEnd\",disposition_type as \"dispositionType\",to_char(disposition_at,'YYYY-MM-DD\"T\"HH24:MI') as \"dispositionAt\""+(op?"":",agreed_price as price")+" from reservations order by reservation_date,reservation_time");
  for(Map<String,Object> x:rs){x.put("history",db.queryForList("select status,changed_at::text as at,actor as \"user\",reason from reservation_history where reservation_id=? order by id",x.get("id")));x.put("resourceIds",db.queryForList("select resource_id from reservation_resources where reservation_id=? order by resource_id",String.class,x.get("id")));}d.put("reservations",rs);
  d.put("payments",op?List.of():db.queryForList("select id,reservation_id as \"reservationId\",payment_date::text as date,method,amount,status from payments order by payment_date,id"));
  d.put("refunds",op?List.of():db.queryForList("select id,reservation_id as \"reservationId\",refund_date::text as date,amount,reference,actor from refunds order by refund_date,id"));
  d.put("users",role(u).equals("Administrador")?db.queryForList("select id,name,email,role,active from users order by name"):List.of());
  d.put("pickups",db.queryForList("select id,deceased_id as \"deceasedId\",client_id as \"clientId\",pickup_address as \"pickupAddress\",destination_address as \"destinationAddress\",pickup_latitude as \"pickupLatitude\",pickup_longitude as \"pickupLongitude\",destination_latitude as \"destinationLatitude\",destination_longitude as \"destinationLongitude\",scheduled_at::date::text as date,to_char(scheduled_at,'HH24:MI') as time,status,notes from pickup_requests order by scheduled_at"));
  d.put("audit",role(u).equals("Administrador")?db.queryForList("select actor_id as \"actorId\",module,record_id as \"recordId\",action,changed_at::text as at from audit_log order by id desc limit 200"):List.of());d.put("requests",op?List.of():db.queryForList("select * from assistance_requests order by created desc"));return Map.of("data",d,"user",u);
 }
 @PostMapping("/assistance") @Transactional public Map<String,Object> assistance(@RequestBody Map<String,Object> p){
  String i=requestId(p,"AS"),ph=str(p,"telefono",20,true),name=str(p,"nombre",150,true),reason=str(p,"motivo",150,true),message=str(p,"mensaje",2000,false);
  require(ph.matches("\\+?[0-9]{8,15}"),"Teléfono inválido");
  lock();
  Map<String,Object> existing=row("select name,phone,reason,message from assistance_requests where id=?",i);
  if(existing!=null){require(name.equals(value(existing,"name"))&&ph.equals(value(existing,"phone"))&&reason.equals(value(existing,"reason"))&&message.equals(value(existing,"message")),"Solicitud ya registrada; no se puede reutilizar el identificador con otros datos");return Map.of("id",i);}
  db.update("insert into assistance_requests(id,name,phone,reason,message) values(?,?,?,?,?)",i,name,ph,reason,message);audit(Map.of("id","PUBLICO"),"requests",i,"CREATE");return Map.of("id",i);
 }
 @PostMapping("/{module}") @Transactional public Map<String,Object> create(@PathVariable String module,@RequestBody Map<String,Object> p,HttpServletRequest r){Map<String,Object> u=user(r);allowed(u,module);lock();if(module.equals("deceased"))checkDeceasedEvidence(p,Map.of(),r);save(module,null,p,u);return state(r);}
 @PutMapping("/{module}/{id}") @Transactional public Map<String,Object> update(@PathVariable String module,@PathVariable String id,@RequestBody Map<String,Object> p,HttpServletRequest r){Map<String,Object> u=user(r);allowed(u,module);lock();if(module.equals("deceased"))checkDeceasedEvidence(p,ref("deceased",id),r);save(module,id,p,u);return state(r);}
 void save(String m,String i,Map<String,Object> p,Map<String,Object> u){boolean fresh=i==null;switch(m){
 case "clients" -> {String n=req(p,"name"),ph=phone(p),e=email(p),a=str(p,"address",250,true),s=req(p,"serviceId"),src=choice(p,"source","Facebook","Instagram","TikTok","Google","Recomendación","Volante","Otro"),cm=choice(p,"contactMethod","Llamada","WhatsApp","Correo","Presencial"),fs=fresh?"Entrante":choice(p,"funnelStage","Entrante","Interesado","Ofertado","Ganado","Perdido");Map<String,Object> svc=ref("services",s);Map<String,Object> old=fresh?Map.of():ref("clients",i);Identity identity=identity(p,old,true);String d=identity.number();if(!fresh&&!value(old,"document_type").equals("LEGADO")&&(!d.equalsIgnoreCase(value(old,"document"))||!identity.type().equals(value(old,"document_type"))||!identity.country().equals(value(old,"document_country"))))deny(role(u).equals("Administrador"));if(!identity.type().equals("RUC"))personName(n,value(old,"name"));require(identity.type().equals("RUC")||n.split("\\s+").length>=2,"Ingresa nombre y apellido");BigDecimal[] loc=coordinates(p,old,a,value(old,"address"),"latitude","longitude","latitude","longitude");require(Boolean.TRUE.equals(svc.get("active"))||s.equals(old.get("service_id")),"Servicio inactivo");String photo=p.containsKey("photo")?str(p,"photo",1400000,false):value(old,"photo");require(photo.isEmpty()||Pattern.matches("data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+",photo),"Imagen inválida");if(fresh){i=id("CL");db.update("insert into clients(id,name,document,document_type,document_country,phone,email,address,service_id,source,contact_method,funnel_stage,created,photo,latitude,longitude) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",i,n,d,identity.type(),identity.country(),ph,e,a,s,src,cm,fs,today(),photo,loc[0],loc[1]);}else db.update("update clients set name=?,document=?,document_type=?,document_country=?,phone=?,email=?,address=?,service_id=?,source=?,contact_method=?,funnel_stage=?,photo=?,latitude=?,longitude=? where id=?",n,d,identity.type(),identity.country(),ph,e,a,s,src,cm,fs,photo,loc[0],loc[1],i);}
 case "deceased" -> {
   Map<String,Object> old=fresh?Map.of():ref("deceased",i);
   String first=DeceasedRules.namePart(str(p,"firstName",40,true)),surname=DeceasedRules.namePart(str(p,"firstSurname",40,true));
   String n=DeceasedRules.normalizeName(first+" "+surname);
   String gender=choice(p,"gender","Masculino","Femenino","Otro","No determinado");
   String identityStatus=choice(p,"identityStatus","VERIFICADO","NO_ENCONTRADO","NO_DISPONIBLE","PASAPORTE_MANUAL","LEGADO");
   String c=req(p,"clientId");
   Identity identity=identity(p,old,false);
   String d=identity.number();
   require(DeceasedRules.validPassport(identity.type(),identity.country(),d),"Número de pasaporte inválido para el país emisor");
   if(!fresh && !value(old,"document_type").equals("LEGADO")
       && (!d.equalsIgnoreCase(value(old,"document"))
       || !identity.type().equals(value(old,"document_type"))
       || !identity.country().equals(value(old,"document_country")))) {
     deny(role(u).equals("Administrador"));
   }
   LocalDate previousDeath=fresh?null:LocalDate.parse(value(old,"death_date"));
   LocalDate dd=DeceasedRules.validateDeathDate(date(p,"deathDate"),today(),fresh,previousDeath);
   LocalDate birth=DeceasedRules.validateBirthDate(optionalDate(p,"birthDate"),dd);
   String place=DeceasedRules.validateOptionalText(str(p,"deathPlace",250,false),"Lugar de fallecimiento",250);
   BigDecimal[] location=coordinates(p,old,place,value(old,"death_place"),"deathLatitude","deathLongitude","death_latitude","death_longitude");
   String relationship=DeceasedRules.validateRelationship(str(p,"relationship",80,false));
   String certificate=DeceasedRules.validateOptionalText(str(p,"certificateReference",80,false),"Referencia del certificado",80);
   Map<String,Object> client=ref("clients",c);
   require(client!=null,"Selecciona un cliente responsable existente");
   if(fresh) {
     i=id("FA");
     db.update("insert into deceased(id,name,document,document_type,document_country,death_date,client_id,birth_date,death_place,relationship,certificate_reference,first_name,first_surname,gender,identity_status,death_latitude,death_longitude) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
       i,n,d,identity.type(),identity.country(),dd,c,birth,place,relationship,certificate,first,surname,gender,identityStatus,location[0],location[1]);
   } else {
     Integer confirmed=db.queryForObject("select count(*) from reservations where deceased_id=? and status in ('En preparación','En ceremonia','Finalizado')",Integer.class,i);
     require(confirmed==0 || (!place.isBlank()&&!relationship.isBlank()&&!certificate.isBlank()),
       "No retires el lugar, parentesco ni referencia del certificado de un servicio confirmado");
     Integer invalidDates=db.queryForObject("select (select count(*) from reservations where deceased_id=? and reservation_date<?)+(select count(*) from pickup_requests where deceased_id=? and scheduled_at::date<?)",Integer.class,i,dd,i,dd);
     require(invalidDates==0,"La fecha de fallecimiento no puede ser posterior a un servicio o recojo registrado");
     db.update("update deceased set name=?,document=?,document_type=?,document_country=?,death_date=?,client_id=?,birth_date=?,death_place=?,relationship=?,certificate_reference=?,first_name=?,first_surname=?,gender=?,identity_status=?,death_latitude=?,death_longitude=? where id=?",
       n,d,identity.type(),identity.country(),dd,c,birth,place,relationship,certificate,first,surname,gender,identityStatus,location[0],location[1],i);
   }
 }
 case "resources" -> {
   deny(role(u).equals("Administrador"));String n=req(p,"name"),kind=choice(p,"kind","REUTILIZABLE","CONSUMIBLE");int capacity=whole(p,"capacity",0,100000),buffer=whole(p,"bufferMinutes",0,1440);boolean ac=active(p);require(!kind.equals("CONSUMIBLE")||buffer==0,"Los consumibles no tienen tiempo de preparación");
   if(fresh){i=id("RE");db.update("insert into resources(id,name,kind,capacity,buffer_minutes,active) values(?,?,?,?,?,?)",i,n,kind,capacity,buffer,ac);}
   else {Map<String,Object> old=ref("resources",i);int used=db.queryForObject("select count(*) from reservation_resources rr join reservations r on r.id=rr.reservation_id where rr.resource_id=? and r.status<>'Cancelada'"+(kind.equals("CONSUMIBLE")?"":" and (r.status<>'Finalizado' or r.reservation_date+r.reservation_time+(r.duration_minutes+rr.buffer_minutes)*interval '1 minute'>?)"),Integer.class,kind.equals("CONSUMIBLE")?new Object[]{i}:new Object[]{i,now()});int all=db.queryForObject("select count(*) from reservation_resources where resource_id=?",Integer.class,i);require(all==0||kind.equals(value(old,"kind")),"No se cambia tipo de recurso con historial");require(used==0||ac&&capacity>=((Number)old.get("capacity")).intValue()&&buffer==((Number)old.get("buffer_minutes")).intValue()||kind.equals("CONSUMIBLE")&&ac&&capacity>=used,"No reduzcas capacidad, cambies preparación o desactives un recurso comprometido");db.update("update resources set name=?,kind=?,capacity=?,buffer_minutes=?,active=? where id=?",n,kind,capacity,buffer,ac,i);}
 }
 case "services" -> {String n=req(p,"name"),des=str(p,"description",500,true);BigDecimal a=amount(p,"price");boolean ac=active(p);Map<String,Object> old=fresh?Map.of():ref("services",i);int d=duration(p,fresh?120:((Number)old.get("duration_minutes")).intValue());if(role(u).equals("Operaciones")){require(!fresh,"Solo el administrador crea servicios y fija precios");deny(a.compareTo((BigDecimal)old.get("price"))==0);}String kind=p.containsKey("serviceKind")?choice(p,"serviceKind","GENERAL","VELORIO","ENTIERRO","CREMACION","INTEGRAL"):fresh?"GENERAL":value(old,"service_kind");
   List<String> resources=p.containsKey("resourceIds")?resourceIds(p):fresh?List.of():db.queryForList("select resource_id from service_resources where service_id=? order by resource_id",String.class,i);
   if(role(u).equals("Operaciones")){deny(kind.equals(value(old,"service_kind"))&&d==((Number)old.get("duration_minutes")).intValue()&&new HashSet<>(resources).equals(new HashSet<>(db.queryForList("select resource_id from service_resources where service_id=?",String.class,i))));}
   for(String rid:resources){Map<String,Object> resource=ref("resources",rid);require(Boolean.TRUE.equals(resource.get("active")),"Recurso inactivo en el catálogo");}
   if(fresh){i=id("SV");db.update("insert into services(id,name,description,price,active,duration_minutes,service_kind) values(?,?,?,?,?,?,?)",i,n,des,a,ac,d,kind);}else db.update("update services set name=?,description=?,price=?,active=?,duration_minutes=?,service_kind=? where id=?",n,des,a,ac,d,kind,i);
   db.update("delete from service_resources where service_id=?",i);for(String rid:resources)db.update("insert into service_resources(service_id,resource_id) values(?,?)",i,rid);
 }
 case "reservations" -> {reserve(i,p,u);return;}
 case "pickups" -> {pickup(i,p,u);return;}
 case "payments" -> {
  require(fresh,"Los pagos no se editan");
  String rid=req(p,"reservationId"),paymentId=requestId(p,"PG"),method=choice(p,"method","Efectivo","Transferencia","Tarjeta");BigDecimal a=amount(p,"amount");
  Map<String,Object> existing=row("select reservation_id,method,amount from payments where id=?",paymentId);
  if(existing!=null){require(rid.equals(value(existing,"reservation_id"))&&method.equals(value(existing,"method"))&&a.compareTo((BigDecimal)existing.get("amount"))==0,"Pago ya registrado; no se puede reutilizar el identificador con otros datos");return;}
  Map<String,Object> res=ref("reservations",rid);require(!value(res,"status").equals("Cancelada"),"Reserva cancelada");BigDecimal due=((BigDecimal)res.get("agreed_price")).subtract(net(rid));require(a.compareTo(due)<=0,"Monto supera saldo");
  db.update("insert into payments(id,reservation_id,payment_date,method,amount,status,actor) values(?,?,?,?,?,?,?)",paymentId,rid,today(),method,a,a.compareTo(due)==0?"Pagado":"Parcial",actor(u));i=paymentId;
 }
 case "users" -> {String n=req(p,"name"),e=email(p),ro=choice(p,"role","Administrador","Atención","Operaciones"),pw=str(p,"password",128,fresh);boolean ac=active(p);require(!fresh||pw.length()>=12,"Contraseña inicial: mínimo 12 caracteres");require(pw.isEmpty()||pw.length()>=12,"Contraseña: mínimo 12 caracteres");if(fresh){i=id("US");db.update("insert into users(id,name,email,password_hash,role,active) values(?,?,?,?,?,?)",i,n,e,hash(pw),ro,ac);}else {ref("users",i);require(!i.equals(u.get("id"))||(ac&&ro.equals("Administrador")),"No puedes retirar tu propio acceso");db.update("update users set name=?,email=?,role=?,active=? where id=?",n,e,ro,ac,i);if(!pw.isEmpty())db.update("update users set password_hash=? where id=?",hash(pw),i);}}
 default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Módulo no disponible");}audit(u,m,i,fresh?"CREATE":"UPDATE");}
 static int whole(Map<String,Object> p,String key,int min,int max){try{int n=new BigDecimal(String.valueOf(p.get(key))).intValueExact();require(n>=min&&n<=max,key+": valor fuera de rango");return n;}catch(NumberFormatException|ArithmeticException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,key+": entero inválido");}}
 static List<String> resourceIds(Map<String,Object> p){Object v=p.get("resourceIds");require(v instanceof List<?> && ((List<?>)v).size()<=50,"Selecciona hasta 50 recursos");List<String> out=new ArrayList<>();for(Object x:(List<?>)v){require(x instanceof String && ((String)x).matches("RE-[A-F0-9]{12}"),"Recurso inválido");require(!out.contains(x),"Recurso repetido");out.add((String)x);}return out;}
 Map<String,Integer> validateResources(List<String> ids,String reservation,LocalDateTime start,LocalDateTime end,boolean same){Map<String,Integer> buffers=new HashMap<>();for(String rid:ids){Map<String,Object> res=ref("resources",rid);require(Boolean.TRUE.equals(res.get("active")),"Recurso no disponible: "+value(res,"name"));int capacity=((Number)res.get("capacity")).intValue(),buffer=((Number)res.get("buffer_minutes")).intValue();if(same){Map<String,Object> snapshot=row("select buffer_minutes from reservation_resources where reservation_id=? and resource_id=?",reservation,rid);require(snapshot!=null,"Asignación de recurso inexistente");buffer=((Number)snapshot.get("buffer_minutes")).intValue();}buffers.put(rid,buffer);
   if(value(res,"kind").equals("CONSUMIBLE")){Integer used=db.queryForObject("select count(*) from reservation_resources rr join reservations r on r.id=rr.reservation_id where rr.resource_id=? and r.id<>? and r.status<>'Cancelada'",Integer.class,rid,reservation);require(used<capacity,"Stock insuficiente: "+value(res,"name"));}
   else {List<FuneralRules.Interval> intervals=new ArrayList<>();for(Map<String,Object> item:db.queryForList("select to_char(r.reservation_date+r.reservation_time,'YYYY-MM-DD HH24:MI:SS') as start_at,to_char(r.reservation_date+r.reservation_time+(r.duration_minutes+rr.buffer_minutes)*interval '1 minute','YYYY-MM-DD HH24:MI:SS') as end_at from reservation_resources rr join reservations r on r.id=rr.reservation_id where rr.resource_id=? and r.id<>? and r.status<>'Cancelada' and r.reservation_date+r.reservation_time<? and r.reservation_date+r.reservation_time+(r.duration_minutes+rr.buffer_minutes)*interval '1 minute'>?",rid,reservation,end.plusMinutes(buffer),start)){intervals.add(new FuneralRules.Interval(LocalDateTime.parse(value(item,"start_at").replace(' ','T')),LocalDateTime.parse(value(item,"end_at").replace(' ','T'))));}require(FuneralRules.capacityAvailable(capacity,start,end.plusMinutes(buffer),intervals),"Recurso ocupado: "+value(res,"name"));}
  }return buffers;}
 void audit(Map<String,Object> u,String module,String record,String action){db.update("insert into audit_log(actor_id,module,record_id,action) values(?,?,?,?)",value(u,"id"),module,record,action);}
 BigDecimal net(String i){return db.queryForObject("select coalesce((select sum(amount) from payments where reservation_id=?),0)-coalesce((select sum(amount) from refunds where reservation_id=?),0)",BigDecimal.class,i,i);}
 void reserve(String i,Map<String,Object> p,Map<String,Object> u){boolean fresh=i==null;Map<String,Object> old=fresh?Map.of():ref("reservations",i);require(fresh||STATES.subList(0,2).contains(value(old,"status")),"Reserva no editable");String c=req(p,"clientId"),f=req(p,"deceasedId"),s=req(p,"serviceId");ref("clients",c);Map<String,Object> deceased=ref("deceased",f),svc=ref("services",s);require(c.equals(deceased.get("client_id")),"El fallecido no corresponde al cliente");require(Boolean.TRUE.equals(svc.get("active"))||s.equals(old.get("service_id")),"Servicio inactivo");LocalDate d=date(p,"date");LocalTime t=time(p);LocalDateTime start=LocalDateTime.of(d,t);require(!d.isBefore(LocalDate.parse(value(deceased,"death_date"))),"Reserva anterior al fallecimiento");boolean unchanged=!fresh&&d.toString().equals(value(old,"reservation_date"))&&t.equals(LocalTime.parse(value(old,"reservation_time")))&&s.equals(old.get("service_id"));require(unchanged||!start.isBefore(now().withSecond(0).withNano(0)),"La reserva debe ser futura");boolean same=!fresh&&s.equals(old.get("service_id"));int dur=((Number)(same?old.get("duration_minutes"):svc.get("duration_minutes"))).intValue();BigDecimal price=(BigDecimal)(same?old.get("agreed_price"):svc.get("price"));if(!fresh&&(net(i).signum()>0||value(old,"status").equals("En preparación")))require(same&&c.equals(old.get("client_id"))&&f.equals(old.get("deceased_id")),"No se cambia contratante, fallecido o servicio confirmado o con pagos");if(!fresh&&value(old,"status").equals("En preparación")){Map<String,Object> responsible=ref("clients",c);require(!value(deceased,"document_type").equals("LEGADO")&&!value(responsible,"document_type").equals("LEGADO")&&!value(deceased,"certificate_reference").isBlank()&&!value(deceased,"death_place").isBlank()&&!value(deceased,"relationship").isBlank(),"El servicio confirmado requiere identificación y datos de defunción");}String kind=value(same?old:svc,"service_kind");LocalDateTime end=start.plusMinutes(dur),wakeStart=optionalDateTime(p,"wakeStart"),wakeEnd=optionalDateTime(p,"wakeEnd"),dispositionAt=optionalDateTime(p,"dispositionAt");String disposition=str(p,"dispositionType",20,false);
 require(FuneralRules.planValid(kind,start,end,wakeStart,wakeEnd,disposition,dispositionAt),"Revisa la secuencia del velorio y entierro/cremación, dentro del horario contratado");
 List<String> resourceIds=db.queryForList(same?"select resource_id from reservation_resources where reservation_id=? order by resource_id":"select resource_id from service_resources where service_id=? order by resource_id",String.class,same?i:s);
 String currentId=fresh?"":i;
 Integer overlap=db.queryForObject("select count(*) from reservations r where r.id<>? and r.status not in ('Cancelada','Finalizado') and (r.deceased_id=? or (r.service_id=? and (? or not exists(select 1 from reservation_resources rr where rr.reservation_id=r.id)))) and (r.reservation_date+r.reservation_time) < ? and (r.reservation_date+r.reservation_time+r.duration_minutes*interval '1 minute') > ?",Integer.class,currentId,f,s,resourceIds.isEmpty(),end,start);require(overlap==0,"Horario no disponible");
 if(wakeEnd!=null){Integer after=db.queryForObject("select count(*) from reservations where id<>? and deceased_id=? and status<>'Cancelada' and disposition_at<?",Integer.class,currentId,f,wakeEnd);require(after==0,"El velorio no puede terminar después del entierro o cremación registrado");}
 if(dispositionAt!=null){Integer beforeWake=db.queryForObject("select count(*) from reservations where id<>? and deceased_id=? and status<>'Cancelada' and wake_end>?",Integer.class,currentId,f,dispositionAt);require(beforeWake==0,"El entierro o cremación debe ser posterior al velorio registrado");Integer duplicated=db.queryForObject("select count(*) from reservations where id<>? and deceased_id=? and status<>'Cancelada' and disposition_at is not null",Integer.class,currentId,f);require(duplicated==0,"Ya existe un entierro o cremación registrado para esta persona");}
 Map<String,Integer> buffers=validateResources(resourceIds,currentId,start,end,same);
 if(fresh){i=id("RS");db.update("insert into reservations(id,client_id,deceased_id,service_id,reservation_date,reservation_time,agreed_price,duration_minutes,service_kind,wake_start,wake_end,disposition_type,disposition_at) values(?,?,?,?,?,?,?,?,?,?,?,?,?)",i,c,f,s,d,t,price,dur,kind,wakeStart,wakeEnd,disposition,dispositionAt);history(i,STATES.get(0),u,"");}else db.update("update reservations set client_id=?,deceased_id=?,service_id=?,reservation_date=?,reservation_time=?,agreed_price=?,duration_minutes=?,service_kind=?,wake_start=?,wake_end=?,disposition_type=?,disposition_at=? where id=?",c,f,s,d,t,price,dur,kind,wakeStart,wakeEnd,disposition,dispositionAt,i);
 db.update("delete from reservation_resources where reservation_id=?",i);for(String rid:resourceIds)db.update("insert into reservation_resources(reservation_id,resource_id,buffer_minutes) values(?,?,?)",i,rid,buffers.get(rid));
 audit(u,"reservations",i,fresh?"CREATE":"UPDATE");}
 void pickup(String i,Map<String,Object> p,Map<String,Object> u){boolean fresh=i==null;Map<String,Object> old=fresh?Map.of():ref("pickup_requests",i);String f=req(p,"deceasedId"),c=req(p,"clientId"),from=str(p,"pickupAddress",250,true),to=str(p,"destinationAddress",250,true),notes=str(p,"notes",500,false),st=choice(p,"status","Solicitado","Programado","En traslado","Completado","Cancelado");BigDecimal[] origin=coordinates(p,old,from,value(old,"pickup_address"),"pickupLatitude","pickupLongitude","pickup_latitude","pickup_longitude"),dest=coordinates(p,old,to,value(old,"destination_address"),"destinationLatitude","destinationLongitude","destination_latitude","destination_longitude");require(!from.equalsIgnoreCase(to),"Origen y destino deben ser diferentes");Map<String,Object> deceased=ref("deceased",f);require(c.equals(deceased.get("client_id")),"Responsable incorrecto");LocalDateTime when=LocalDateTime.of(date(p,"date"),time(p));require(!when.toLocalDate().isBefore(LocalDate.parse(value(deceased,"death_date"))),"Recojo anterior al fallecimiento");if(!fresh){LocalDateTime previous=LocalDateTime.parse(value(old,"scheduled_at").replace(' ','T'));require(when.equals(previous.withSecond(0).withNano(0))||!when.isBefore(now().withSecond(0).withNano(0)),"La nueva fecha de recojo debe ser futura");}if(!List.of("Completado","Cancelado").contains(st)){Integer another=db.queryForObject("select count(*) from pickup_requests where deceased_id=? and id<>? and status not in ('Completado','Cancelado')",Integer.class,f,fresh?"":i);require(another==0,"Ya existe un traslado abierto para esta persona");}if(fresh){require(st.equals("Solicitado")&&!when.isBefore(now().withSecond(0).withNano(0)),"Nueva solicitud: estado Solicitado y fecha futura");i=id("RC");db.update("insert into pickup_requests(id,deceased_id,client_id,pickup_address,destination_address,scheduled_at,status,notes,pickup_latitude,pickup_longitude,destination_latitude,destination_longitude) values(?,?,?,?,?,?,?,?,?,?,?,?)",i,f,c,from,to,when,st,notes,origin[0],origin[1],dest[0],dest[1]);}else{String before=value(old,"status");require(!List.of("Completado","Cancelado").contains(before),"Traslado cerrado");require(st.equals(before)||(PICK.indexOf(st)==PICK.indexOf(before)+1)||st.equals("Cancelado")&&PICK.indexOf(before)<2,"Transición de traslado inválida");if(role(u).equals("Atención"))require(st.equals(before),"Solo Operaciones cambia estado de traslado");if(!st.equals(before)&&List.of("En traslado","Completado").contains(st))require(!when.isAfter(now()),"No se puede iniciar o completar un traslado futuro");db.update("update pickup_requests set deceased_id=?,client_id=?,pickup_address=?,destination_address=?,scheduled_at=?,status=?,notes=?,pickup_latitude=?,pickup_longitude=?,destination_latitude=?,destination_longitude=? where id=?",f,c,from,to,when,st,notes,origin[0],origin[1],dest[0],dest[1],i);}if(fresh||!st.equals(old.get("status")))db.update("insert into pickup_history(pickup_id,status,actor) values(?,?,?)",i,st,actor(u));audit(u,"pickups",i,fresh?"CREATE":"UPDATE");}
 void history(String id,String status,Map<String,Object> u,String reason){db.update("insert into reservation_history(reservation_id,status,actor,reason) values(?,?,?,?)",id,status,actor(u),reason);}
 @PostMapping("/reservations/{id}/{action}") @Transactional public Map<String,Object> transition(@PathVariable String id,@PathVariable String action,@RequestBody Map<String,Object> p,HttpServletRequest r){Map<String,Object> u=user(r);lock();Map<String,Object> old=ref("reservations",id);String before=value(old,"status"),next,reason="";if(action.equals("status")){allowed(u,"status");next=req(p,"status");require(STATES.indexOf(before)>=0&&STATES.indexOf(before)<3&&STATES.get(STATES.indexOf(before)+1).equals(next),"Transición inválida");if(next.equals("En preparación")){Map<String,Object> deceased=ref("deceased",value(old,"deceased_id"));Map<String,Object> responsible=ref("clients",value(old,"client_id"));require(!value(deceased,"document_type").equals("LEGADO")&&!value(responsible,"document_type").equals("LEGADO")&&!value(deceased,"certificate_reference").isBlank()&&!value(deceased,"death_place").isBlank()&&!value(deceased,"relationship").isBlank(),"Completa identificación, lugar, relación y referencia del certificado antes de confirmar");require(!value(deceased,"document_type").equals("PASAPORTE")||FuneralRules.country(value(deceased,"document_country")),"Completa el país del pasaporte del fallecido");require(!value(responsible,"document_type").equals("PASAPORTE")||FuneralRules.country(value(responsible,"document_country")),"Completa el país del pasaporte del responsable");}if(next.equals("En ceremonia")||next.equals("Finalizado")){LocalDateTime scheduled=LocalDateTime.of(LocalDate.parse(value(old,"reservation_date")),LocalTime.parse(value(old,"reservation_time")));require(!scheduled.isAfter(now()),"No se puede ejecutar o finalizar un servicio antes de su inicio programado");if(next.equals("Finalizado")){String wake=value(old,"wake_end"),disposition=value(old,"disposition_at");if(!wake.isEmpty())require(!LocalDateTime.parse(wake.replace(' ','T')).isAfter(now()),"El velorio aún no termina según su horario");if(!disposition.isEmpty())require(!LocalDateTime.parse(disposition.replace(' ','T')).isAfter(now()),"El entierro o cremación aún no está programado para realizarse");}}}else if(action.equals("cancel")){allowed(u,"reservations");require(STATES.subList(0,2).contains(before),"No se puede cancelar este estado");reason=str(p,"reason",500,true);require(net(id).signum()==0,"Registra devolución antes de cancelar");next="Cancelada";}else if(action.equals("refund")){deny(role(u).equals("Administrador"));require(STATES.subList(0,2).contains(before),"Devolución solo antes de ceremonia");BigDecimal a=amount(p,"amount");require(a.compareTo(net(id))<=0,"Devolución excede monto abonado");db.update("insert into refunds(id,reservation_id,refund_date,amount,reference,actor) values(?,?,?,?,?,?)",id("RF"),id,today(),a,str(p,"reference",250,true),actor(u));audit(u,"reservations",id,"REFUND");return state(r);}else throw new ResponseStatusException(HttpStatus.NOT_FOUND);db.update("update reservations set status=? where id=?",next,id);history(id,next,u,reason);audit(u,"reservations",id,action.equals("cancel")?"CANCEL":"STATUS");return state(r);}
 @PostMapping("/requests/{id}/status") @Transactional public Map<String,Object> requestStatus(@PathVariable String id,@RequestBody Map<String,Object> p,HttpServletRequest r){Map<String,Object> u=user(r);allowed(u,"requests");ref("assistance_requests",id);db.update("update assistance_requests set status=? where id=?",choice(p,"status","Pendiente","Atendida"),id);audit(u,"requests",id,"STATUS");return state(r);}
 @ExceptionHandler(ResponseStatusException.class) public ResponseEntity<Map<String,String>> error(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(Map.of("error",Objects.toString(e.getReason(),"Operación no permitida")));}
 @ExceptionHandler(DataIntegrityViolationException.class) public ResponseEntity<Map<String,String>> conflict(DataIntegrityViolationException e){return ResponseEntity.status(409).body(Map.of("error","Datos duplicados o relación incompatible con registros existentes"));}
}