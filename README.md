# NeuroFit API

API REST para **NeuroFit**, un centro de psicología, terapia física y rehabilitación. Gestiona pacientes, servicios y citas, y es el backend de [NeuroFit-WEB](https://github.com/JesusAyquipa/NeuroFit-WEB).

## Tecnologías

- **Java 17** y **Spring Boot 4**
- **Spring Web MVC** para los endpoints REST
- **Spring Data JPA / Hibernate** para la persistencia
- **PostgreSQL 16** levantado con **Docker Compose**
- **Maven** (incluye Maven Wrapper)

## Arquitectura

El proyecto está organizado en capas:

```text
src/main/java/com/neurofit/api
├── controller/   ← Endpoints REST (pacientes, servicios, citas)
├── model/        ← Entidades JPA
├── repository/   ← Acceso a datos con Spring Data JPA
└── config/       ← Configuración de CORS para el frontend
```

### Modelo de datos

```text
pacientes (id, nombre, apellidos, dni UNIQUE, telefono, correo, fecha_nacimiento)
servicios (id, nombre, descripcion, precio, duracion_minutos)
citas     (id, fecha_hora, estado, notas, paciente_id → pacientes, servicio_id → servicios)
```

Cada cita pertenece obligatoriamente a un paciente y a un servicio (`@ManyToOne`).

## Endpoints

| Método | Ruta              | Descripción                  |
|--------|-------------------|------------------------------|
| GET    | `/api/pacientes`  | Lista todos los pacientes    |
| POST   | `/api/pacientes`  | Registra un paciente         |
| GET    | `/api/servicios`  | Lista todos los servicios    |
| POST   | `/api/servicios`  | Registra un servicio         |
| GET    | `/api/citas`      | Lista todas las citas        |
| POST   | `/api/citas`      | Registra una cita            |

### Ejemplos

```bash
# Registrar un paciente
curl -X POST http://localhost:8080/api/pacientes \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Ana","apellidos":"Torres","dni":"12345678","telefono":"999888777","correo":"ana@correo.com"}'

# Registrar una cita (paciente 1, servicio 1)
curl -X POST http://localhost:8080/api/citas \
  -H "Content-Type: application/json" \
  -d '{"fechaHora":"2026-12-20T10:00:00","estado":"PENDIENTE","paciente":{"id":1},"servicio":{"id":1}}'
```

## Cómo ejecutarlo

Requisitos: **Java 17+** y **Docker**.

```bash
# 1. Levantar PostgreSQL
docker compose up -d

# 2. Iniciar la API (crea las tablas automáticamente)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

La contraseña de la base de datos se lee de la variable de entorno `DB_PASSWORD`; si no existe, usa la del `docker-compose.yml` local.

## Autor

**Jesus Francisco Ayquipa Ayquipa** · [GitHub](https://github.com/JesusAyquipa)
