# NeuroFit API

API REST para **NeuroFit**, un centro de psicología, terapia física y rehabilitación. Gestiona pacientes, servicios y citas, y es el backend de [NeuroFit-WEB](https://github.com/JesusAyquipa/NeuroFit-WEB).

## Tecnologías

- **Java 17** y **Spring Boot 4**
- **Spring Web MVC** para los endpoints REST
- **Spring Data JPA / Hibernate** para la persistencia
- **Spring Security + JWT** (jjwt) para proteger los endpoints de gestión
- **Bean Validation** (`@Valid`) y manejo global de errores con `@RestControllerAdvice`
- **springdoc-openapi** para la documentación interactiva (Swagger UI)
- **JUnit 5, Mockito y MockMvc** para las pruebas, con **H2** en memoria
- **PostgreSQL 16** levantado con **Docker Compose**
- **Maven** (incluye Maven Wrapper)

## Arquitectura

El proyecto está organizado en capas:

```text
src/main/java/com/neurofit/api
├── controller/   ← Endpoints REST (auth, pacientes, servicios, citas)
├── service/      ← Lógica de negocio y reglas de las citas
├── dto/          ← Peticiones validadas (*Request), respuestas (*Response) y ApiError
├── exception/    ← Excepciones de dominio y GlobalExceptionHandler
├── mapper/       ← Conversión entidad ⇄ DTO
├── model/        ← Entidades JPA y enum EstadoCita
├── repository/   ← Acceso a datos con Spring Data JPA
├── security/     ← Filtro JWT, utilidades de tokens y SecurityFilterChain (incluye CORS)
└── config/       ← Swagger/OpenAPI y carga inicial de servicios
```

### Modelo de datos

```text
pacientes (id, nombre, apellidos, dni UNIQUE, telefono, correo, fecha_nacimiento)
servicios (id, nombre, descripcion, precio, duracion_minutos)
citas     (id, fecha_hora, motivo, estado, paciente_id → pacientes, servicio_id → servicios)
```

- Cada cita pertenece obligatoriamente a un paciente y a un servicio (`@ManyToOne`).
- `estado` es un enum: `PENDIENTE` (por defecto), `CONFIRMADA`, `COMPLETADA`, `CANCELADA`.
- Al arrancar con la tabla `servicios` vacía, se carga un catálogo inicial (Evaluación Inicial, Terapia Física y Rehabilitación, Rehabilitación Neurológica, Psicología y Salud Mental).

## Endpoints

| Método | Ruta                               | Acceso   | Descripción                                                  |
|--------|------------------------------------|----------|--------------------------------------------------------------|
| POST   | `/api/auth/login`                  | Público  | Devuelve un token JWT                                        |
| POST   | `/api/pacientes`                   | Público  | Registra un paciente (si el DNI ya existe, actualiza sus datos) |
| GET    | `/api/pacientes`                   | Token    | Lista todos los pacientes                                    |
| GET    | `/api/servicios`                   | Público  | Lista el catálogo de servicios                               |
| POST   | `/api/servicios`                   | Token    | Crea un servicio                                             |
| GET    | `/api/citas`                       | Token    | Lista todas las citas, ordenadas por fecha                   |
| GET    | `/api/citas/{id}`                  | Token    | Obtiene una cita                                             |
| POST   | `/api/citas`                       | Token    | Agenda una cita `PENDIENTE` (responde 201)                   |
| PUT    | `/api/citas/{id}`                  | Token    | Edita paciente, servicio, fecha y motivo                     |
| PATCH  | `/api/citas/{id}/cancelar`         | Token    | Cancela la cita (se conserva en el historial)                |
| GET    | `/api/citas/paciente/{pacienteId}` | Token    | Historial de citas de un paciente                            |

La documentación interactiva está en **`http://localhost:8080/docs`** (Swagger UI). Usa el botón *Authorize* con el token obtenido en el login.

### Ejemplos

```bash
# Registrar un paciente (lo usa el formulario de NeuroFit-WEB)
curl -X POST http://localhost:8080/api/pacientes \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Ana","apellidos":"Torres","dni":"12345678","telefono":"999888777","correo":"ana@correo.com"}'

# Iniciar sesión y guardar el token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"correo":"admin@neurofit.pe","password":"admin123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

# Agendar una cita (paciente 1, servicio 1)
curl -X POST http://localhost:8080/api/citas \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"pacienteId":1,"servicioId":1,"fechaHora":"2026-12-20T10:00:00","motivo":"Dolor lumbar"}'
```

### Reglas de negocio de las citas

- No se puede editar una cita `CANCELADA` o `COMPLETADA` → **409 Conflict**.
- No se puede cancelar una cita ya cancelada o completada → **409 Conflict**.
- El paciente y el servicio deben existir → **404 Not Found**.

## Validaciones y errores

Las peticiones se validan con `@Valid`: campos obligatorios, formato de documento (8–15 letras o números), teléfono, correo, fecha de la cita en el futuro, longitudes máximas… Todas las respuestas de error tienen el mismo formato:

```json
{
  "timestamp": "2026-12-18T22:51:40.66",
  "status": 400,
  "error": "Bad Request",
  "mensaje": "Hay campos con errores",
  "path": "/api/citas/4",
  "errores": {
    "motivo": "El motivo es obligatorio",
    "fechaHora": "La cita debe programarse en una fecha futura"
  }
}
```

| Código | Cuándo                                                        |
|--------|---------------------------------------------------------------|
| 400    | Validación fallida, JSON mal formado o parámetro con tipo incorrecto |
| 404    | Recurso o ruta inexistente                                    |
| 409    | Regla de negocio incumplida o conflicto con datos existentes  |
| 500    | Error inesperado (se registra en el log, sin exponer detalles) |

## Seguridad y CORS

- Sesiones *stateless*: cada petición protegida debe enviar `Authorization: Bearer <token>`. Los tokens duran 24 horas.
- CORS se configura en un único lugar, el `SecurityFilterChain`, y solo admite orígenes `http://localhost:*` y `http://127.0.0.1:*` (Live Server, Vite, etc.).

## Cómo ejecutarlo

Requisitos: **Java 17+** y **Docker**.

```bash
# 1. Levantar PostgreSQL
docker compose up -d

# 2. Iniciar la API (crea/actualiza las tablas automáticamente)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

### Pruebas

```bash
./mvnw test
```

No necesitan Docker: usan H2 en memoria (perfil `test`). Incluyen tests unitarios del servicio de citas (Mockito), tests de la capa web con `@WebMvcTest` (validación, errores y seguridad) y un test de integración con el ciclo de vida completo de una cita.

La contraseña de la base de datos se lee de la variable de entorno `DB_PASSWORD`; si no existe, usa la del `docker-compose.yml` local.

## Autor

**Jesus Francisco Ayquipa Ayquipa** · [GitHub](https://github.com/JesusAyquipa)
