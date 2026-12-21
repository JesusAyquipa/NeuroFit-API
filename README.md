# NeuroFit API

API REST para **NeuroFit**, un centro de psicología, terapia física y rehabilitación. Gestiona pacientes, servicios y citas, y es el backend de [NeuroFit-WEB](https://github.com/JesusAyquipa/NeuroFit-WEB).

Forma parte de un proyecto full-stack de tres repositorios:

| Repositorio | Qué es |
|-------------|--------|
| **NeuroFit-API** | Esta API REST con Spring Boot 4, PostgreSQL y JWT |
| [NeuroFit-WEB](https://github.com/JesusAyquipa/NeuroFit-WEB) | Web pública donde los pacientes se registran |
| [NeuroFit-Admin](https://github.com/JesusAyquipa/NeuroFit-Admin) | Panel administrativo en React: agenda, citas y pacientes |

## Tecnologías

- **Java 17** y **Spring Boot 4**
- **Spring Web MVC** para los endpoints REST
- **Spring Data JPA / Hibernate** para la persistencia
- **Spring Security + JWT** (jjwt) con rol `ADMIN` y contraseñas cifradas con **BCrypt**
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
├── model/        ← Entidades JPA (Paciente, Servicio, Cita, Usuario) y enums EstadoCita / Rol
├── repository/   ← Acceso a datos con Spring Data JPA
├── security/     ← Filtro JWT, emisión/validación de tokens, login con BCrypt y SecurityFilterChain (incluye CORS)
└── config/       ← Swagger/OpenAPI y carga inicial de servicios y del administrador
```

### Modelo de datos

```text
pacientes (id, nombre, apellidos, dni UNIQUE, telefono, correo, fecha_nacimiento)
servicios (id, nombre, descripcion, precio, duracion_minutos)
citas     (id, fecha_hora, motivo, estado, paciente_id → pacientes, servicio_id → servicios)
usuarios  (id, correo UNIQUE, password_hash, rol, activo)
```

- Cada cita pertenece obligatoriamente a un paciente y a un servicio (`@ManyToOne`).
- `estado` es un enum: `PENDIENTE` (por defecto), `CONFIRMADA`, `COMPLETADA`, `CANCELADA`.
- Al arrancar con la tabla `servicios` vacía, se carga un catálogo inicial (Evaluación Inicial, Terapia Física y Rehabilitación, Rehabilitación Neurológica, Psicología y Salud Mental).

## Endpoints

| Método | Ruta                               | Acceso   | Descripción                                                  |
|--------|------------------------------------|----------|--------------------------------------------------------------|
| POST   | `/api/auth/login`                  | Público  | Valida correo y contraseña y devuelve un token JWT           |
| POST   | `/api/pacientes`                   | Público  | Registra un paciente (si el DNI ya existe, actualiza sus datos) |
| GET    | `/api/pacientes`                   | ADMIN    | Lista todos los pacientes                                    |
| GET    | `/api/servicios`                   | Público  | Lista el catálogo de servicios                               |
| POST   | `/api/servicios`                   | ADMIN    | Crea un servicio                                             |
| GET    | `/api/citas`                       | ADMIN    | Lista citas por fecha. Filtros opcionales: `?estado=PENDIENTE&desde=2026-12-01&hasta=2026-12-31` |
| GET    | `/api/citas/resumen`               | ADMIN    | Totales: pendientes, de hoy (sin canceladas), canceladas, total y pacientes |
| GET    | `/api/citas/{id}`                  | ADMIN    | Obtiene una cita                                             |
| POST   | `/api/citas`                       | ADMIN    | Agenda una cita `PENDIENTE` (responde 201)                   |
| PUT    | `/api/citas/{id}`                  | ADMIN    | Edita paciente, servicio, fecha y motivo                     |
| PATCH  | `/api/citas/{id}/cancelar`         | ADMIN    | Cancela la cita (se conserva en el historial)                |
| GET    | `/api/citas/paciente/{pacienteId}` | ADMIN    | Historial de citas de un paciente                            |

La documentación interactiva está en **`http://localhost:8080/docs`** (Swagger UI). Usa el botón *Authorize* con el token obtenido en el login (sin el prefijo `Bearer`).

### Ejemplos

```bash
# Registrar un paciente (lo usa el formulario de NeuroFit-WEB)
curl -X POST http://localhost:8080/api/pacientes \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Ana","apellidos":"Torres","dni":"12345678","telefono":"999888777","correo":"ana@correo.com"}'

# Iniciar sesión con el administrador definido en .env y guardar el token
set -a; . ./.env; set +a
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"correo\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" | sed 's/.*"token":"\([^"]*\)".*/\1/')

# Agendar una cita (paciente 1, servicio 1)
curl -X POST http://localhost:8080/api/citas \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"pacienteId":1,"servicioId":1,"fechaHora":"2027-03-15T10:00:00","motivo":"Dolor lumbar"}'
```

### Reglas de negocio de las citas

- No se puede editar una cita `CANCELADA` o `COMPLETADA` → **409 Conflict**.
- No se puede cancelar una cita ya cancelada o completada → **409 Conflict**.
- El paciente y el servicio deben existir → **404 Not Found**.
- Al agendar, la fecha debe ser futura. Al editar, solo se exige si se cambia la fecha: así se puede corregir el motivo de una cita que ya pasó → **400** con el error en `fechaHora`.

## Validaciones y errores

Las peticiones se validan con `@Valid`: campos obligatorios, formato de documento (8–15 letras o números), teléfono, correo, longitudes máximas… Todas las respuestas de error tienen el mismo formato:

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
| 401    | Falta el token, es inválido o expiró, o el login es incorrecto |
| 403    | Token válido pero sin el rol necesario                        |
| 404    | Recurso o ruta inexistente                                    |
| 409    | Regla de negocio incumplida o conflicto con datos existentes  |
| 500    | Error inesperado (se registra en el log, sin exponer detalles) |

## Seguridad y CORS

- **Login** (`POST /api/auth/login`): Spring Security valida el correo y la contraseña contra la tabla `usuarios`. Las contraseñas se guardan solo como hash **BCrypt**. Si el correo no existe, la contraseña es incorrecta o el usuario está desactivado, la respuesta es la misma: 401 `Correo o contraseña incorrectos`.
- **Token JWT** firmado con HMAC-SHA. Lleva el correo (`sub`) y el rol (`rol`) y dura `JWT_EXPIRATION_MINUTES` (8 horas por defecto).
- **Sesiones *stateless***: cada petición protegida debe enviar `Authorization: Bearer <token>`. Las rutas de gestión exigen el rol `ADMIN`.
- Las respuestas **401** y **403** usan el mismo formato `ApiError` que el resto de errores.
- CORS se configura en un único lugar, el `SecurityFilterChain`, y solo admite orígenes `http://localhost:*` y `http://127.0.0.1:*` (Live Server, Vite, etc.).

## Configuración (variables de entorno)

La API no tiene secretos en el código. Se leen de variables de entorno o de un archivo `.env` en la carpeta del proyecto, que está en `.gitignore` y que leen tanto la API como `docker compose`:

```bash
cp .env.example .env
openssl rand -base64 48      # pega el resultado en JWT_SECRET
```

| Variable                 | Obligatoria | Descripción |
|--------------------------|-------------|-------------|
| `JWT_SECRET`             | Sí          | Clave para firmar los tokens, en Base64 y de al menos 256 bits. Sin ella la API no arranca. |
| `ADMIN_EMAIL`            | Primera vez | Correo del primer administrador. |
| `ADMIN_PASSWORD`         | Primera vez | Contraseña del primer administrador (mínimo 12 caracteres). |
| `DB_PASSWORD`            | No          | Contraseña de PostgreSQL (por defecto `secret`, solo para desarrollo local). |
| `JWT_EXPIRATION_MINUTES` | No          | Duración del token (por defecto 480). |

- El administrador se crea al arrancar **solo si no existe ninguno**. Después, cambiar `ADMIN_PASSWORD` no modifica la contraseña guardada.
- Si cambias `JWT_SECRET`, todos los tokens emitidos dejan de ser válidos. Es la forma de "cerrar todas las sesiones".
- `DB_PASSWORD` solo se aplica cuando Docker crea el volumen por primera vez. Para cambiarla en un volumen existente hay que hacer `ALTER USER admin PASSWORD ...` o recrear el volumen.
- Las primeras versiones de este repositorio tenían una clave JWT y una contraseña de administrador escritas en el código. Ya no se usan: tanto esas credenciales como los tokens firmados con aquella clave son rechazados.

## Cómo ejecutarlo

Requisitos: **Java 17+** y **Docker**.

```bash
# 0. Configurar las variables (ver sección anterior)
cp .env.example .env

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

No necesitan Docker: usan H2 en memoria (perfil `test`). Tienen su propia clave JWT de prueba. Incluyen:

- Tests unitarios del servicio de citas (Mockito) y de la generación y validación de tokens (firma, expiración, clave inválida).
- Tests de la capa web con `@WebMvcTest`: validación, errores, 401 sin token o con token manipulado, 403 sin rol ADMIN.
- Tests de integración: login con BCrypt y uso del token, y el ciclo de vida completo de una cita.

## Autor

**Jesus Francisco Ayquipa Ayquipa** · [GitHub](https://github.com/JesusAyquipa)
