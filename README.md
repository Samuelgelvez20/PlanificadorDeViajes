# Planificador de Viajes — Backend (`TRV-101`)

Backend distribuido para la plataforma **Planificador de Viajes**, construido como un **proyecto Maven multimódulo** con **Java 21**, **Spring Boot `3.5.16`**, **Spring Cloud `2025.0.3`** y **Arquitectura Hexagonal (Ports & Adapters)** estricta en cada microservicio.

---

## 1. Stack Tecnológico y Coordenadas Maven

- **GroupId:** `com.travelplanner`
- **ArtifactId raíz:** `travel-planner-backend` (`packaging: pom`, versión `0.1.0-SNAPSHOT`)
- **Lenguaje / Compilación:** Java 21 (`maven.compiler.release = 21`)
- **Frameworks base:** Spring Boot `3.5.16`, Spring Cloud `2025.0.3`, Spring Security 6
- **Seguridad JWT:** `io.jsonwebtoken` (JJWT `0.13.0`)
- **Persistencia y Migraciones:** PostgreSQL (Database-per-Service) + Spring Data JPA + Flyway
- **Resiliencia y Caché:** Redis + Resilience4j (`spring-cloud-starter-circuitbreaker-resilience4j`)
- **Documentación API:** Springdoc OpenAPI `2.10.3`
- **Gobernanza Arquitectónica:** ArchUnit `1.5.1` (`archunit-junit5`)

---

## 2. Estructura General del Repositorio

```text
PlanificadorDeViajes/
├── pom.xml                          # POM padre multimódulo y gestión centralizada de versiones (BOM)
├── .env.example                     # Plantilla de variables de entorno (sin secretos reales)
├── .gitignore                       # Exclusiones de Maven, Java, IDEs y archivos .env reales
├── README.md                        # Documentación arquitectónica y guía del repositorio
├── api-gateway/                     # Módulo 1 (:8080) - Gateway perimetral, CORS único y validación JWT
├── auth-service/                    # Módulo 2 (:8081) - Autenticación JWT (Access/Refresh) y RBAC
├── trip-service/                    # Módulo 3 (:8082) - Viajes, itinerarios, presupuesto y colaboradores
└── external-provider-service/       # Módulo 4 (:8083) - Clima (Open-Meteo) y divisas (Frankfurter)
```

### Archivos Raíz
- **[pom.xml](pom.xml):** Hereda de `spring-boot-starter-parent:3.5.16`, declara los 4 submódulos y centraliza en `<dependencyManagement>` las dependencias de Spring Cloud, JJWT, Springdoc OpenAPI y ArchUnit, además de fijar la compilación con Java 21 (`-parameters`).
- **[.env.example](.env.example):** Define las variables esperadas para JWT (`JWT_SECRET`, expiraciones), CORS (`CORS_ALLOWED_ORIGINS`), bases aisladas (`auth_db` en puerto `5432` y `trip_db` en puerto `5433`), Redis (`6379`), URLs internas de los servicios, APIs externas y credenciales iniciales del administrador seed.
- **[.gitignore](.gitignore):** Protege el repositorio evitando subir `target/`, archivos de IDE, claves (`*.pem`, `*.key`, `*.p12`, `*.jks`) y cualquier `.env` real (manteniendo únicamente `.env.example`).

---

## 3. Cómo Está Distribuida la Arquitectura Hexagonal

Cada uno de los cuatro microservicios implementa internamente **Arquitectura Hexagonal (Ports & Adapters)** bajo su paquete raíz `com.travelplanner.<servicio>`. El objetivo es aislar la lógica de negocio de los detalles técnicos (Spring, HTTP, JPA, Redis, JJWT, clientes externos) para que el núcleo sea independiente, testeable y fácil de evolucionar.

### Regla de Dependencias

```text
infrastructure  ──▶  application  ──▶  domain
(adaptadores)        (casos de uso)    (núcleo puro)
```

1. **`domain/` (Núcleo de negocio puro)**
   - **Regla estricta:** **CERO** dependencias de Spring Framework, Jakarta Persistence (`jakarta.persistence`), Hibernate, Jackson, JJWT o Resilience4j. Solo Java estándar.
   - `domain/model/`: Entidades de dominio, *Value Objects*, enumeraciones e invariantes de negocio.
   - `domain/exception/`: Excepciones semánticas propias del negocio (desacopladas de códigos HTTP).
   - `domain/port/in/`: **Puertos de entrada** — interfaces que definen los casos de uso que expone el microservicio.
   - `domain/port/out/`: **Puertos de salida** — interfaces que definen lo que el dominio necesita del mundo exterior (persistencia, encriptación, emisión/validación de tokens, caché, proveedores externos).

2. **`application/` (Capa de orquestación)**
   - **Regla estricta:** Depende **únicamente** de `domain` (nunca de `infrastructure`).
   - `application/dto/`: Comandos, consultas y resultados de aplicación (p. ej. `record`s puros de Java).
   - `application/usecase/`: Implementaciones de los puertos `domain/port/in` que coordinan modelos de dominio y llaman a los puertos `domain/port/out`.

3. **`infrastructure/` (Adaptadores técnicos y configuración)**
   - Depende de `application` y `domain` para conectar el núcleo con tecnologías concretas.
   - `infrastructure/adapter/in/`: **Adaptadores primarios** (quienes invocan los casos de uso).
     - En servicios REST (`auth-service`, `trip-service`, `external-provider-service`): `rest/controller`, `rest/dto`, `rest/mapper` y `rest/advice` (manejo global de errores con RFC 7807 `ProblemDetail`).
     - En `api-gateway`: `filter/` para los filtros globales reactivos de Spring Cloud Gateway.
   - `infrastructure/adapter/out/`: **Adaptadores secundarios** (quienes implementan los puertos `domain/port/out`).
     - Persistencia JPA (`persistence/entity`, `persistence/repository`, `persistence/mapper`, `persistence/adapter`), seguridad (`security/`), clientes HTTP (`client/`) o caché (`cache/`).
   - `infrastructure/config/`: Configuración de Spring (beans de casos de uso, Spring Security 6, CORS/rutas del Gateway, OpenAPI).

> **Nota sobre `package-info.java`:** Cada paquete hexagonal incluye un archivo `package-info.java` que documenta la responsabilidad exacta de la capa y garantiza que Git conserve la estructura completa de carpetas desde el inicio.

### Protección Automatizada con ArchUnit

Cada módulo incluye en `src/test/java` una suite `HexagonalArchitectureTest.java` que falla la compilación/test (`mvn test`) si alguien rompe las fronteras arquitectónicas:
- Verifica que `..domain..` no dependa de `..application..` ni `..infrastructure..`.
- Verifica que `..domain..` no importe frameworks (`org.springframework..`, `jakarta.persistence..`, `org.hibernate..`, `com.fasterxml.jackson..`, `io.jsonwebtoken..`, `io.github.resilience4j..`).
- Verifica que `..application..` no dependa de `..infrastructure..`.
- En los microservicios internos (`auth-service`, `trip-service`, `external-provider-service`), prohíbe explícitamente la anotación `@CrossOrigin` en clases o métodos para hacer cumplir que **CORS viva únicamente en `api-gateway`**.

---

## 4. Detalle de Cada Módulo

| Módulo | Puerto | Responsabilidad Principal | Base de Datos / Infra | Responsable |
| :--- | :---: | :--- | :--- | :--- |
| `api-gateway` | `8080` | Enrutamiento, validación JWT perimetral, CORS único y Swagger UI agregado | Spring Cloud Gateway (WebFlux), Redis | Samuel |
| `auth-service` | `8081` | Registro, Login (JWT Access + Refresh), RBAC (4 roles) y gestión admin de roles | PostgreSQL (`auth_db`) + Flyway | Samuel |
| `trip-service` | `8082` | CRUD de viajes, validaciones, colaboradores y actividades con presupuesto | PostgreSQL (`trip_db`) + Flyway | Samuel (Core/Colab) & Andrés (Actividades) |
| `external-provider-service` | `8083` | Clima (Open-Meteo) y divisas (Frankfurter) con caché Redis y Resilience4j | Redis + Resilience4j | Andrés |

### 4.1. `api-gateway` (`com.travelplanner.gateway`, puerto `8080`)
- **Ticket asociado:** `TRV-103` (Samuel).
- **Tecnologías:** `spring-cloud-starter-gateway-server-webflux`, `spring-boot-starter-data-redis-reactive`, `spring-boot-starter-actuator`, `jjwt`, `springdoc-openapi-starter-webflux-ui`, `archunit-junit5`.
- **Rutas preconfiguradas en `application.yml`:**
  - `/api/v1/auth/**`, `/api/v1/admin/**` → `auth-service` (`http://localhost:8081`)
  - `/api/v1/trips/**` → `trip-service` (`http://localhost:8082`)
  - `/api/v1/external/**` → `external-provider-service` (`http://localhost:8083`)
- **Distribución de paquetes:**
  ```text
  com.travelplanner.gateway
  ├── ApiGatewayApplication.java
  ├── domain/
  │   ├── model/            # TokenClaims, AuthenticatedPrincipal
  │   ├── exception/        # Excepciones de validación JWT perimetral
  │   └── port/
  │       ├── in/           # Casos de uso de validación en el perímetro
  │       └── out/          # TokenValidatorPort
  ├── application/
  │   └── usecase/          # Implementación de validación y extracción de claims
  └── infrastructure/
      ├── adapter/
      │   ├── in/filter/    # Filtros globales WebFlux (validación JWT, cabeceras X-User-*, ProblemDetail)
      │   └── out/security/ # Adaptador JJWT para validar firma y expiración
      └── config/           # CORS centralizado, rutas y Swagger UI agregado
  ```
- **Tests:** `HexagonalArchitectureTest` + carpetas `domain/`, `application/`, `infrastructure/` en `src/test/java`.

### 4.2. `auth-service` (`com.travelplanner.auth`, puerto `8081`)
- **Ticket asociado:** `TRV-102` (Samuel).
- **Tecnologías:** `spring-boot-starter-web`, `spring-boot-starter-security`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`, `flyway-core`, `flyway-database-postgresql`, `postgresql`, `jjwt`, `springdoc-openapi-starter-webmvc-ui`, `spring-security-test`, `archunit-junit5`.
- **Persistencia:** Conectado a `auth_db` (`localhost:5432`) con `ddl-auto: validate`, `open-in-view: false` y migraciones Flyway en `src/main/resources/db/migration/`.
- **Distribución de paquetes:**
  ```text
  com.travelplanner.auth
  ├── AuthServiceApplication.java
  ├── domain/
  │   ├── model/            # User, Role (USER, COLLABORATOR, AGENT, ADMIN), Permission, RefreshToken
  │   ├── exception/        # Excepciones de negocio de autenticación/RBAC
  │   └── port/
  │       ├── in/           # Casos de uso: registro, login, refresh, gestión admin de roles
  │       └── out/          # UserRepositoryPort, RoleRepositoryPort, RefreshTokenRepositoryPort, PasswordEncoderPort, TokenProviderPort
  ├── application/
  │   ├── dto/              # Comandos, consultas y resultados de aplicación
  │   └── usecase/          # Implementación de casos de uso
  └── infrastructure/
      ├── adapter/
      │   ├── in/rest/      # controller/, dto/, mapper/, advice/ (ProblemDetail RFC 7807)
      │   └── out/
      │       ├── persistence/ # entity/, repository/, mapper/, adapter/
      │       └── security/    # BCryptPasswordEncoderAdapter, JwtTokenProviderAdapter
      └── config/           # Spring Security 6, wiring de beans, DataSeeder y OpenAPI
  ```
- **Tests:** `HexagonalArchitectureTest` + carpetas `domain/`, `application/`, `infrastructure/` en `src/test/java`.

### 4.3. `trip-service` (`com.travelplanner.trip`, puerto `8082`)
- **Tickets asociados:** `TRV-104 (Core)` y `TRV-106 (Authz)` (Samuel); extensión de actividades/presupuesto en `TRV-104 / 106 (Ext)` (Andrés con revisión de Samuel).
- **Tecnologías:** `spring-boot-starter-web`, `spring-boot-starter-security`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`, `flyway-core`, `flyway-database-postgresql`, `postgresql`, `jjwt`, `springdoc-openapi-starter-webmvc-ui`, `spring-security-test`, `archunit-junit5`.
- **Persistencia:** Conectado a `trip_db` (`localhost:5433`) con `ddl-auto: validate`, `open-in-view: false` y migraciones Flyway en `src/main/resources/db/migration/`.
- **Distribución de paquetes:**
  ```text
  com.travelplanner.trip
  ├── TripServiceApplication.java
  ├── domain/
  │   ├── model/            # Trip, Activity, TripCollaborator, reglas de fechas y presupuesto
  │   ├── exception/        # Excepciones de negocio de viajes y permisos
  │   └── port/
  │       ├── in/           # Casos de uso de viajes, actividades y colaboradores
  │       └── out/          # TripRepositoryPort, ActivityRepositoryPort, CollaboratorRepositoryPort
  ├── application/
  │   ├── dto/              # Comandos, consultas y resultados de aplicación
  │   └── usecase/          # Orquestación de CRUD, presupuesto y reglas de colaboración
  └── infrastructure/
      ├── adapter/
      │   ├── in/rest/      # controller/ (@PreAuthorize), dto/, mapper/, advice/ (ProblemDetail RFC 7807)
      │   └── out/
      │       ├── persistence/ # entity/, repository/, mapper/, adapter/
      │       └── security/    # Filtro stateless JWT / propagación de identidad desde el Gateway
      └── config/           # Spring Security 6 (@EnableMethodSecurity), wiring de beans y OpenAPI
  ```
- **Tests:** `HexagonalArchitectureTest` + carpetas `domain/`, `application/`, `infrastructure/` en `src/test/java`.

### 4.4. `external-provider-service` (`com.travelplanner.external`, puerto `8083`)
- **Ticket asociado:** `TRV-105` (Andrés).
- **Tecnologías:** `spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`, `spring-boot-starter-data-redis`, `spring-boot-starter-aop`, `spring-cloud-starter-circuitbreaker-resilience4j`, `springdoc-openapi-starter-webmvc-ui`, `archunit-junit5`.
- **Configuración base (`application.yml`):** Endpoints de Open-Meteo y Frankfurter parametrizados, Redis (`localhost:6379`) y parámetros de TTL diferenciados (`30` minutos para clima y `6` horas para divisas).
- **Distribución de paquetes:**
  ```text
  com.travelplanner.external
  ├── ExternalProviderServiceApplication.java
  ├── domain/
  │   ├── model/            # WeatherForecast, CurrencyConversion, DataSource (LIVE/CACHE/FALLBACK)
  │   ├── exception/        # Excepciones de integraciones externas
  │   └── port/
  │       ├── in/           # GetWeatherUseCase, ConvertCurrencyUseCase
  │       └── out/          # WeatherProviderPort, CurrencyProviderPort, ExternalCachePort
  ├── application/
  │   ├── dto/              # Consultas y resultados de aplicación
  │   └── usecase/          # Orquestación caché Redis + proveedor + fallback controlado
  └── infrastructure/
      ├── adapter/
      │   ├── in/rest/      # controller/, dto/, mapper/, advice/ (ProblemDetail RFC 7807)
      │   └── out/
      │       ├── client/   # RestClient hacia Open-Meteo y Frankfurter + Resilience4j (3s timeout, Circuit Breaker, Fallback)
      │       └── cache/    # Adaptador Redis con TTL diferenciado
      └── config/           # Configuración de RestClient, Redis, Resilience4j, beans y OpenAPI
  ```
- **Tests:** `HexagonalArchitectureTest` + carpetas `domain/`, `application/`, `infrastructure/` en `src/test/java`.

---

## 5. Acuerdos Técnicos del Equipo (Reglas de Oro)

1. **CORS exclusivo en `api-gateway`:** Prohibido anotar controladores con `@CrossOrigin` en `auth-service`, `trip-service` o `external-provider-service` (validado automáticamente por ArchUnit).
2. **Propagación de identidad JWT:** El Access Token incluye `sub` (`userId`), `email`, `roles` y `permissions`; los servicios validan permisos con `@PreAuthorize` de forma stateless sin consultar `auth_db`.
3. **Database-per-Service:** `auth_db` y `trip_db` son bases completamente independientes.
4. **Contrato de errores unificado (RFC 7807):** Todos los servicios devuelven respuestas de error estándar usando `ProblemDetail` de Spring Boot 3.
5. **Flujo de Git y secretos:** Uso de ramas por ticket (`feat/TRV-102-jwt-auth`, `feat/TRV-105-external-cache`), *Conventional Commits* y prohibición absoluta de versionar credenciales o `JWT_SECRET` reales.

---

## 6. Comandos de Uso Local

```bash
# 1. Preparar variables de entorno locales (no subir .env)
cp .env.example .env

# 2. Compilar todo el proyecto y ejecutar las pruebas (incluye ArchUnit)
mvn test

# 3. Compilar sin ejecutar pruebas
mvn clean compile

# 4. Ejecutar pruebas de un módulo específico
mvn -pl auth-service test
```

### Arranque con Docker Compose

Copia `.env.example` a `.env` y completa `JWT_SECRET` con 32 bytes aleatorios en Base64. Define contraseñas distintas para `AUTH_DB_PASSWORD` y `TRIP_DB_PASSWORD`. Conserva esas contraseñas al reutilizar los volúmenes de PostgreSQL.

```bash
docker compose config --quiet
docker compose up --build -d
docker compose ps
docker compose down
```

Consulta `/actuator/health` en los puertos 8080 a 8083. Compose conecta los servicios por DNS interno. PostgreSQL usa el puerto 5432 en ambos contenedores y expone auth_db en 5432 y trip_db en 5433 en la máquina local. Redis escucha en 6379. Los volúmenes conservan las bases al detener el entorno.
