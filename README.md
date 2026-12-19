# NeuroFit API

API REST para **NeuroFit**, un centro de psicología, terapia física y rehabilitación. Gestiona pacientes, servicios y citas, y es el backend de [NeuroFit-WEB](https://github.com/JesusAyquipa/NeuroFit-WEB).

## Tecnologías

- **Java 17** y **Spring Boot 4**
- **Spring Web MVC** para los endpoints REST
- **Spring Data JPA / Hibernate** para la persistencia
- **Spring Security + JWT** (jjwt) para proteger los endpoints de gestión
- **springdoc-openapi** para la documentación interactiva (Swagger UI)
- **PostgreSQL 16** levantado con **Docker Compose**
- **Maven** (incluye Maven Wrapper)

## Arquitectura

El proyecto está organizado en capas:

```text
src/main/java/com/neurofit/api
├── controller/   ← Endpoints REST (auth, pacientes, servicios, citas)
├── dto/          ← Objetos de entrada/salida (records) desacoplados de las entidades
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
| POST   | `/api/citas`                       | Token    | Agenda una cita para un paciente y servicio existentes       |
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

La contraseña de la base de datos se lee de la variable de entorno `DB_PASSWORD`; si no existe, usa la del `docker-compose.yml` local.

## Autor

**Jesus Francisco Ayquipa Ayquipa** · [GitHub](https://github.com/JesusAyquipa)
