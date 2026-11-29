# Veranum Core Habitación


## Seguridad JWT y autorización RBAC

Actualización verificada el 29 de noviembre de 2026.

El microservicio incorpora Spring Security y OAuth2 Resource Server
para validar los JWT emitidos por veranum_coreusuario.

Las instrucciones de ejecución y ejemplos HTTP anteriores
deben complementarse con esta configuración de seguridad.

### Tecnologías de seguridad

- Spring Security 7.1.1.
- OAuth2 Resource Server.
- JWT con algoritmo HS256.
- NimbusJwtDecoder.
- Spring Security Test.
- JUnit Jupiter.
- Mockito.
- MockMvc.

### Configuración JWT

| Elemento | Configuración |
|---|---|
| Algoritmo | HS256 |
| Emisor | veranum-coreusuario |
| Clave | JWT_SECRET |
| Longitud mínima | 32 bytes UTF-8 |
| Sesiones | STATELESS |
| Claim de identidad | sub |
| Claim de autorización | rol |
| Vigencia habitual | 3600 segundos |

La vigencia es configurada por Core Usuario.

Configuración en application.properties:

```properties
jwt.secret=${JWT_SECRET}
springdoc.swagger-ui.persistAuthorization=false
```

Core Habitación debe utilizar la misma clave JWT que Core Usuario
y Core Reserva.

Recuperar la variable de entorno en PowerShell:

```powershell
$env:JWT_SECRET = [Environment]::GetEnvironmentVariable("JWT_SECRET", "User")
Test-Path Env:JWT_SECRET
```

Nunca publicar la clave real ni los tokens JWT.

### Archivos incorporados

| Archivo | Responsabilidad |
|---|---|
| JwtConfig.java | Validación de firma, emisor y expiración |
| SecurityConfig.java | Autenticación y autorización RBAC |
| OpenApiConfig.java | Configuración Bearer JWT en Swagger |
| JwtConfigTest.java | Pruebas criptográficas |
| SecurityConfigTest.java | Pruebas de autorización HTTP |

### Matriz de permisos

| Método | Endpoint | ADMIN | RECEPCIONISTA | CLIENTE |
|---|---|---|---|---|
| GET | /api/v1/habitaciones | Sí | Sí | Sí |
| GET | /api/v1/habitaciones/{id} | Sí | Sí | Sí |
| GET | /api/v1/habitaciones/disponibles | Sí | Sí | Sí |
| POST | /api/v1/habitaciones | Sí | No | No |
| PUT | /api/v1/habitaciones/{id} | Sí | No | No |
| PUT | /api/v1/habitaciones/{id}/estado | Sí | Sí | No |
| DELETE | /api/v1/habitaciones/{id} | Sí | No | No |

Swagger UI y OpenAPI permanecen accesibles sin autenticación.

### Flujo entre microservicios

```mermaid
flowchart LR
    U[Core Usuario 8081] -->|Emite JWT| C[Cliente]
    C -->|Bearer JWT| R[Core Reserva 8082]
    C -->|Bearer JWT| H[Core Habitacion 8083]
    R -->|Propaga JWT| H
    H --> D[(MySQL)]
```

Core Reserva propaga el JWT del usuario autenticado mediante
RestClient al consultar una habitación.

Core Habitación valida localmente el token recibido.

### Autenticación

Obtener el token mediante:

```http
POST http://localhost:8081/api/v1/auth/login
Content-Type: application/json
```

Utilizar las credenciales de un usuario autorizado.

Enviar el token en las solicitudes protegidas:

```http
GET http://localhost:8083/api/v1/habitaciones
Authorization: Bearer <JWT>
```

### Respuestas de seguridad

| Código HTTP | Descripción |
|---|---|
| 401 Unauthorized | Token ausente, inválido o expirado |
| 403 Forbidden | Permisos insuficientes |
| 200 OK | Consulta autorizada |

Las respuestas mantienen la estructura ApiResponse.

### Swagger con JWT

Swagger UI:

http://localhost:8083/swagger-ui.html

OpenAPI:

http://localhost:8083/v3/api-docs

1. Obtener JWT desde Core Usuario.
2. Abrir Swagger UI.
3. Presionar Authorize.
4. Ingresar únicamente el token, sin el prefijo Bearer.
5. Ejecutar el endpoint correspondiente.
6. Verificar el código HTTP.

### Pruebas automatizadas

| Clase | Pruebas | Fallos | Errores |
|---|---:|---:|---:|
| JwtConfigTest | 4 | 0 | 0 |
| SecurityConfigTest | 6 | 0 | 0 |
| VeranumCorehabitacionApplicationTests | 1 | 0 | 0 |
| TOTAL | 11 | 0 | 0 |

Pruebas JWT:

- Aceptar token válido.
- Rechazar firma incorrecta.
- Rechazar token expirado.
- Rechazar emisor incorrecto.

Pruebas HTTP:

- Rechazar solicitud sin JWT.
- Permitir listado ADMIN.
- Permitir consulta por ID CLIENTE.
- Impedir eliminación CLIENTE.
- Impedir eliminación RECEPCIONISTA.
- Permitir eliminación ADMIN con servicio simulado.

Las pruebas MockMvc utilizan JWT firmados con claves ficticias
y servicios simulados mediante Mockito.

La prueba contextLoads requiere MySQL y la configuración JWT.

Resultado Maven:

```text
Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Tiempo de construcción: 37,381 segundos.

### Compilación y ejecución

```powershell
.\mvnw.cmd clean install
```

Ejecutar pruebas:

```powershell
.\mvnw.cmd test
```

Ejecutar JAR:

```powershell
java -jar .\target\veranum_corehabitacion-0.0.1-SNAPSHOT.jar
```

Resultado comprobado:

```text
Spring Boot 4.1.1
Java 17.0.19
Tomcat started on port 8083
Started VeranumCorehabitacionApplication
```

Tiempo de inicio: 9,051 segundos.

### Pruebas funcionales verificadas

| Prueba | Resultado |
|---|---|
| GET sin JWT | 401 |
| Listado ADMIN | 200 |
| Consulta por ID CLIENTE | 200 |
| Habitaciones disponibles CLIENTE | 200 |
| Eliminación denegada CLIENTE | 403 |
| Integración Reserva - Habitación | Correcta |
| Regla de capacidad desde Reserva | 400 |
| Esquema Swagger Bearer JWT | Correcto |

La integración se verificó mediante una solicitud de reserva
con capacidad superior a la permitida.

Core Reserva consultó Core Habitación propagando el JWT
y rechazó la solicitud mediante su regla de negocio.

### Estrategia Git para seguridad

```text
feature/jwt-security
        |
        v
     develop
        |
        v
       main
```

### Consideraciones de seguridad

- No publicar contraseñas, claves secretas ni tokens.
- Utilizar HTTPS en un entorno productivo.
- Considerar rotación y gestión centralizada de claves.
- Evaluar firma asimétrica y revocación de tokens.
- Incorporar validación de audiencia cuando corresponda.
- Las pruebas aprobadas no representan cobertura total del código.
- La seguridad implementada corresponde al entorno de desarrollo.

### Estado de la integración

```text
SPRING SECURITY              COMPLETADO
AUTENTICACION JWT            COMPLETADO
AUTORIZACION RBAC            COMPLETADO
SWAGGER BEARER JWT           COMPLETADO
PRUEBAS AUTOMATIZADAS        11/11
MAVEN CLEAN INSTALL          BUILD SUCCESS
EJECUCION JAR                CORRECTA
INTEGRACION CON RESERVA      VERIFICADA
```

---


Microservicio encargado de la gestión de habitaciones del sistema hotelero **Veranum**.

Permite crear, consultar, actualizar, cambiar el estado y eliminar habitaciones mediante una API REST desarrollada con Spring Boot.

---

## Tecnologías utilizadas

- Java 17
- Spring Boot 4.1.1
- Spring Web MVC
- Spring Data JPA
- Hibernate
- MySQL
- Jakarta Validation
- Maven
- Swagger / OpenAPI
- Postman
- Git / GitHub

---

## Arquitectura

El microservicio utiliza una arquitectura por capas:

```text
Controller
    ↓
Service
    ↓
Repository
    ↓
JPA / Hibernate
    ↓
MySQL
```

Estructura principal:

```text
src/main/java/com/veranum/corehabitacion
│
├── controller
│   └── HabitacionController.java
│
├── dto
│   ├── ApiResponse.java
│   ├── EstadoHabitacionRequest.java
│   ├── HabitacionRequest.java
│   └── HabitacionResponse.java
│
├── exception
│   ├── BusinessException.java
│   ├── GlobalExceptionHandler.java
│   └── ResourceNotFoundException.java
│
├── model
│   └── Habitacion.java
│
├── repository
│   └── HabitacionRepository.java
│
├── service
│   └── HabitacionService.java
│
└── VeranumCorehabitacionApplication.java
```

---

## Puerto

El microservicio utiliza el puerto:

```text
8083
```

URL base:

```text
http://localhost:8083
```

---

## Base de datos

El microservicio utiliza una base de datos MySQL independiente:

```text
veranum_habitacion
```

Crear la base de datos:

```sql
CREATE DATABASE veranum_habitacion;
```

La tabla `habitaciones` es creada automáticamente por Hibernate mediante:

```properties
spring.jpa.hibernate.ddl-auto=update
```

---

## Configuración de MySQL

Archivo:

```text
src/main/resources/application.properties
```

Configuración principal:

```properties
spring.application.name=veranum_corehabitacion

server.port=8083

spring.datasource.url=jdbc:mysql://localhost:3306/veranum_habitacion?useSSL=false&serverTimezone=America/Santiago&allowPublicKeyRetrieval=true
spring.datasource.username=${DB_USER:root}
spring.datasource.password=${DB_PASSWORD:}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

Si no se configuran variables de entorno, el proyecto utiliza:

```text
Usuario MySQL: root
Contraseña: vacía
```

---

## Modelo Habitacion

La entidad `Habitacion` contiene:

```text
id
numero
tipo
precioPorNoche
estado
```

Ejemplo:

```json
{
  "id": 1,
  "numero": "101",
  "tipo": "SIMPLE",
  "precioPorNoche": 45000,
  "estado": "DISPONIBLE"
}
```

---

## Tipos de habitación

El sistema admite los siguientes tipos:

```text
SIMPLE
DOBLE
FAMILIAR
```

En el sistema Veranum se consideran las siguientes capacidades:

```text
SIMPLE   → 1 huésped
DOBLE    → 2 huéspedes
FAMILIAR → 4 huéspedes
```

---

## Estados de habitación

Los estados permitidos son:

```text
DISPONIBLE
OCUPADA
MANTENIMIENTO
```

Las validaciones impiden registrar estados diferentes.

---

# Endpoints REST

URL base:

```text
http://localhost:8083/api/v1/habitaciones
```

## Crear habitación

```http
POST /api/v1/habitaciones
```

Ejemplo:

```json
{
  "numero": "304",
  "tipo": "FAMILIAR",
  "precioPorNoche": 95000,
  "estado": "DISPONIBLE"
}
```

Respuesta exitosa:

```text
201 Created
```

Ejemplo:

```json
{
  "codigo": 201,
  "mensaje": "Habitación creada correctamente",
  "error": false,
  "data": {
    "id": 4,
    "numero": "304",
    "tipo": "FAMILIAR",
    "precioPorNoche": 95000.0,
    "estado": "DISPONIBLE"
  }
}
```

---

## Listar habitaciones

```http
GET /api/v1/habitaciones
```

Respuesta:

```text
200 OK
```

---

## Buscar habitación por ID

```http
GET /api/v1/habitaciones/{id}
```

Ejemplo:

```text
GET /api/v1/habitaciones/2
```

Respuesta exitosa:

```text
200 OK
```

Si el ID no existe:

```text
404 Not Found
```

Ejemplo:

```json
{
  "codigo": 404,
  "mensaje": "Habitación no encontrada con ID: 3",
  "error": true,
  "data": null
}
```

---

## Listar habitaciones disponibles

```http
GET /api/v1/habitaciones/disponibles
```

Devuelve únicamente habitaciones cuyo estado sea:

```text
DISPONIBLE
```

---

## Actualizar habitación

```http
PUT /api/v1/habitaciones/{id}
```

Ejemplo:

```text
PUT /api/v1/habitaciones/2
```

Body:

```json
{
  "numero": "202",
  "tipo": "DOBLE",
  "precioPorNoche": 70000,
  "estado": "DISPONIBLE"
}
```

Respuesta:

```text
200 OK
```

---

## Cambiar estado

```http
PUT /api/v1/habitaciones/{id}/estado
```

Ejemplo:

```text
PUT /api/v1/habitaciones/2/estado
```

Body:

```json
{
  "estado": "MANTENIMIENTO"
}
```

Estados permitidos:

```text
DISPONIBLE
OCUPADA
MANTENIMIENTO
```

---

## Eliminar habitación

```http
DELETE /api/v1/habitaciones/{id}
```

Ejemplo:

```text
DELETE /api/v1/habitaciones/3
```

Respuesta:

```json
{
  "codigo": 200,
  "mensaje": "Habitación eliminada correctamente",
  "error": false,
  "data": null
}
```

---

# Validaciones

El microservicio valida:

- Número de habitación obligatorio.
- Número de habitación único.
- Tipo obligatorio.
- Tipo válido: `SIMPLE`, `DOBLE` o `FAMILIAR`.
- Precio por noche obligatorio.
- Precio mayor que cero.
- Estado obligatorio.
- Estado válido: `DISPONIBLE`, `OCUPADA` o `MANTENIMIENTO`.

Ejemplo de regla de negocio:

Si se intenta registrar nuevamente:

```text
numero = 101
```

el servidor responde:

```text
400 Bad Request
```

con:

```json
{
  "codigo": 400,
  "mensaje": "Ya existe una habitación con el número 101",
  "error": true,
  "data": null
}
```

---

# Formato de respuestas

La API utiliza una estructura estándar:

```json
{
  "codigo": 200,
  "mensaje": "Mensaje de respuesta",
  "error": false,
  "data": {}
}
```

Esto permite mantener respuestas uniformes entre los microservicios del sistema Veranum.

---

# Manejo de excepciones

El proyecto utiliza:

```text
BusinessException
ResourceNotFoundException
GlobalExceptionHandler
```

Principales respuestas HTTP:

```text
200 → operación correcta
201 → recurso creado
400 → validación o regla de negocio
404 → recurso no encontrado
500 → error interno
```

---

# Swagger / OpenAPI

Swagger se encuentra habilitado mediante Springdoc OpenAPI.

Interfaz:

```text
http://localhost:8083/swagger-ui.html
```

También puede accederse mediante:

```text
http://localhost:8083/swagger-ui/index.html
```

Especificación OpenAPI:

```text
http://localhost:8083/v3/api-docs
```

Swagger documenta los endpoints bajo:

```text
Gestión de Habitaciones
```

Incluyendo:

```text
Buscar habitación por ID
Actualizar habitación
Eliminar habitación
Cambiar estado de habitación
Listar habitaciones
Crear una habitación
Listar habitaciones disponibles
```

---

# Requisitos

Para ejecutar el proyecto se requiere:

```text
Java 17
Maven Wrapper
MySQL
Git
```

Comprobar Java:

```powershell
java -version
```

Debe mostrar Java 17.

---

# JAVA_HOME

Ejemplo utilizado durante el desarrollo:

```powershell
$env:JAVA_HOME = "C:\Users\Usuario\.jdks\ms-17.0.19"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
```

Comprobar:

```powershell
$env:JAVA_HOME
java -version
```

---

# Clonar repositorio

```powershell
git clone https://github.com/ViktorD30/veranum_corehabitacion.git
```

Entrar al proyecto:

```powershell
cd veranum_corehabitacion
```

---

# Maven

Limpiar el proyecto:

```powershell
.\mvnw.cmd clean
```

Compilar:

```powershell
.\mvnw.cmd compile
```

Ejecutar pruebas:

```powershell
.\mvnw.cmd test
```

Generar JAR:

```powershell
.\mvnw.cmd package
```

Instalar en el repositorio Maven local:

```powershell
.\mvnw.cmd install
```

Durante las verificaciones del proyecto se obtuvo:

```text
Tests run: 1
Failures: 0
Errors: 0
Skipped: 0
BUILD SUCCESS
```

---

# Ejecutar con Spring Boot

```powershell
.\mvnw.cmd spring-boot:run
```

La aplicación debe iniciar en:

```text
http://localhost:8083
```

---

# Ejecutar el JAR

Después de:

```powershell
.\mvnw.cmd package
```

se genera:

```text
target/veranum_corehabitacion-0.0.1-SNAPSHOT.jar
```

Ejecutar:

```powershell
java -jar .\target\veranum_corehabitacion-0.0.1-SNAPSHOT.jar
```

La salida esperada incluye:

```text
Tomcat started on port 8083
Started VeranumCorehabitacionApplication
```

---

# Persistencia

La persistencia fue comprobada directamente en MySQL.

Ejemplo de registros:

```text
101 | SIMPLE   | 45000 | DISPONIBLE
202 | DOBLE    | 70000 | MANTENIMIENTO
304 | FAMILIAR | 95000 | DISPONIBLE
```

Las operaciones realizadas mediante la API se reflejan directamente en la tabla:

```text
habitaciones
```

---

# Pruebas realizadas con Postman

Se verificaron:

```text
POST   → 201 Created
GET    → 200 OK
GET ID → 200 OK
GET disponibles → 200 OK
PUT    → 200 OK
PUT estado → 200 OK
DELETE → 200 OK
GET ID inexistente → 404 Not Found
POST número duplicado → 400 Bad Request
```

---

# Estrategia Git

El proyecto utiliza las ramas:

```text
main
develop
feature/corehabitacion
```

Flujo:

```text
feature/corehabitacion
        ↓
     develop
        ↓
       main
```

Los cambios funcionales se desarrollan inicialmente en `feature/corehabitacion` antes de integrarse a las ramas superiores.

---

# Relación con Veranum Core

El sistema Veranum está compuesto por microservicios independientes:

```text
veranum_coreusuario      → puerto 8081
veranum_corereserva      → puerto 8082
veranum_corehabitacion   → puerto 8083
veranum_corepago         → puerto 8084
```

`veranum_corehabitacion` administra exclusivamente la información y estado de las habitaciones.

El microservicio de reservas puede consultar los datos de una habitación mediante API REST utilizando su identificador.

Ejemplo:

```text
veranum_corereserva
        │
        │ HTTP / REST
        ▼
veranum_corehabitacion
        │
        ▼
GET /api/v1/habitaciones/{id}
```

Esto permite mantener separadas las bases de datos y responsabilidades de cada microservicio.

---

# Autor

Proyecto académico desarrollado para el sistema hotelero **Veranum Core**.