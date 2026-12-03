# E-Commerce Backend Service

Tienda online. Este proyecto es una API REST desarrollada en **Java** utilizando el ecosistema de **Spring Boot**. Está diseñado bajo una arquitectura por capas (Controlador -> Servicio -> Repositorio) con DTOs.

El objetivo principal es consolidar habilidades técnicas y ganar la solidez necesaria para afrontar retos de nivel profesional en el desarrollo Backend.

---

## Roadmap funcional

El sistema se construye de forma incremental:

- [x] **Catálogo de productos:** paginación, búsqueda y filtros básicos por precio, categoría y disponibilidad (borrado lógico).
- [x] **Seguridad y control de accesos:** Spring Security, JWT stateless, access token, refresh token y roles (`ROLE_USER`, `ROLE_ADMIN`).
- [ ] **Carrito de compras con Redis:** almacenamiento temporal con TTL y validación de stock.
- [ ] **Wishlist con PostgreSQL:** lista de deseos persistente y relacionada con el usuario.
- [ ] **Pedidos y pasarelas de pago:** Stripe y PayPal aplicando el patrón Strategy.
- [ ] **Chat en tiempo real:** WebSockets con protocolo STOMP.
- [ ] **Docker, tests de integración y CI:** Testcontainers, Docker Compose y automatización.

---

## Estado actual

Implementado:

- Registro, login, refresh token y logout.
- Catálogo de productos con paginación y filtros básicos.
- Seguridad con JWT y roles.
- Migraciones con Flyway y documentación OpenAPI.
- Configuración separada por perfiles (`dev`, `test`, `prod`).

En curso / pendiente:

- Hardening de seguridad: rotación de refresh tokens, manejo de errores, CORS y tests.
- Carrito con Redis.
- Wishlist con PostgreSQL.
- Pedidos y pagos con Stripe/PayPal.
- Chat con WebSockets.
- Docker y CI.

---

## Stack Tecnológico

- **Lenguaje:** Java 25
- **Framework Principal:** Spring Boot 4.x
- **Persistencia:** Spring Data JPA / Hibernate
- **Bases de Datos:** PostgreSQL (relacional) y Redis (carrito/caché)
- **Seguridad:** Spring Security, JWT, BCrypt
- **Infraestructura:** Docker y Docker Compose (pendiente)
- **Documentación:** Swagger UI / OpenAPI
- **Gestor de Dependencias:** Maven

---

## Configuración y perfiles

La aplicación usa perfiles de Spring para separar entornos:

| Perfil | Uso | Características |
|---|---|---|
| `dev` | Desarrollo local | Valores locales por defecto, Swagger activo, SQL logging activo |
| `test` | Tests automatizados | Testcontainers inyecta la BD, Swagger desactivado |
| `prod` | Producción | Variables de entorno obligatorias, Swagger desactivado |

El perfil por defecto es `dev`. En producción se debe definir `SPRING_PROFILES_ACTIVE=prod` y proporcionar las variables obligatorias:

```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://host:5432/db_ecommerce
SPRING_DATASOURCE_USERNAME=usuario
SPRING_DATASOURCE_PASSWORD=password
JWT_SECRET=secreto_de_al_menos_32_bytes
```

Para desarrollo local no necesitas definir variables: `application-dev.properties` ya incluye valores por defecto. Si quieres sobrescribirlos, usa `.env.example` como plantilla. **Spring Boot no lee `.env` automáticamente**; se carga desde Docker Compose, IntelliJ o el sistema operativo.

---

## Cómo ejecutar en local

1. Ten PostgreSQL disponible en `localhost:5432` y una base de datos llamada `db_ecommerce`.
2. Arranca la aplicación:

```bash
./mvnw spring-boot:run
```

En Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

3. Abre Swagger UI en `http://localhost:9555/api/v1/docs-visual`.

---

## Infraestructura de desarrollo (pendiente)

El entorno local con Docker Compose (PostgreSQL + Redis) se implementará en una fase posterior. Cuando esté disponible, se levantará con:

```bash
docker compose up -d
```