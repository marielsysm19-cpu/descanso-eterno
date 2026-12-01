# Estado de verificación

Base consultada por GitHub: `d2cff2de011d9f5f29275b3d768055d3885abe31` (16/10/2026). El repositorio contiene la interfaz CRM, recojo independiente, cinco controladores Java, DTOs y repositorios; el SQL original es MySQL mientras `pom.xml` usa PostgreSQL. Cuatro repositorios contienen persistencia pendiente; el de clientes consulta una tabla `clientes` que no coincide con `clients` del esquema.

La actualización conserva los originales en Git y añade una integración relacional. Los controladores anteriores se conservan bajo un perfil inactivo `legacy-no-integrado`, ya que sus contratos Long/SQL son incompatibles con los identificadores de la interfaz y no deben exponerse sin autenticación. No se debe activar dicho perfil. El nuevo controlador implementa las operaciones equivalentes con el contrato usado por el frontend. Las aportaciones previas no se borran; revisar la diferencia Git antes de integrar.

| Sprint | HU | Cambios propuestos en el paquete | Verificación pendiente |
|---|---|---|---|
| 1 | CV-9 | CRM completo, campos originales, alta JDBC, duplicados | Registro y edición real |
| 1 | CV-10 | Fallecido asociado al cliente, documento y fecha | Asociación y fechas |
| 1 | CV-13 | Catálogo, duración, recojo y traslado independiente, historial de traslado | Alta y cambio de estados |
| 1 | CV-16 | Reserva, referencia, horario, duración y precio contratado | Solapamientos y concurrencia |
| 1 | CV-17 | Listado, filtro, detalle y saldos | Búsqueda visual |
| 1 | CV-20 | Pagos, saldo y validación de montos | Pago parcial/total/duplicado |
| 1 | CV-28 | Login PBKDF2, sesión HTTP y roles | Login/logout/roles |
| 1 | CV-29 | Alta de usuarios y contraseña inicial | Duplicados y acceso |
| 2 | HU05 | Filtro de servicios activos | Filtro y selección |
| 2 | HU12 | Transiciones de reserva y registro de actor/fecha | Transiciones inválidas |
| 3 | HU03 | Edición de cliente con preservación de fecha | Edición y cancelación |
| 3 | HU09 | Edición de reserva con protección de pagos | Cambios permitidos/bloqueados |
| 3 | HU13 | Búsqueda de seguimiento | Permisos y resultados vacíos |
| 4 | HU06 | Edición de catálogo, precio, duración y disponibilidad | Conservación de precio contratado |
| 4 | HU11 | Cancelación con motivo y devolución registrada | Cancelación con/sin pago |
| 4 | HU14 | Historial de cambios sin truncar | Secuencia completa |
| 4 | HU17 | Roles, activación, cambio de contraseña | Prueba de restricciones backend |

## Decisiones propuestas (confirmar con equipo)
- Una unidad de capacidad por servicio de catálogo, duración por defecto de 120 minutos editable. Si hay varias salas/vehículos, se requiere modelar recursos individuales.
- Los estados operativos y financieros son independientes. Los adelantos se devuelven por fuera del sistema; aquí se registra el comprobante de devolución, no se procesa dinero.
- Atención registra y edita clientes/fallecidos/reservas/pagos y recojo; Operaciones gestiona catálogo, seguimiento y traslados; Administrador tiene acceso completo. Confirmar contra Jira.
- El recojo puede anteceder la reserva, siguiendo el flujo original. Se añade tabla `pickup_requests` para representar esa entidad. No se migra el esquema MySQL ni datos productivos automáticamente.
- Se conserva un conjunto de servicios iniciales; no se insertan familias ficticias. La base debe ser nueva y exclusiva del proyecto. No se usa SQLite ni servidor Python; Python solo aplica los cambios.

## Límites
El entorno no dispone de Maven, servidor PostgreSQL ni acceso DNS a GitHub. La consulta del repositorio mediante el conector fue posible, pero no la clonación en el entorno de empaquetado. No se ejecutó Spring Boot, PostgreSQL ni la interfaz integrada. Tampoco se verificó Jira privado. Los 17 elementos se cotejaron por nombre con el Excel; no equivalen a 17 aceptaciones aprobadas. La actualización requiere pruebas antes de ser entregada como definitiva.
