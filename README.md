# Planificador de Viajes — Backend (`TRV-101`)

Backend distribuido en arquitectura de **microservicios** y **Arquitectura Hexagonal (Ports & Adapters)** construido con **Java 21** y **Spring Boot 3**.

## Módulos y Propiedad

| Módulo | Puerto | Responsabilidad Principal | Base de Datos / Infra | Owner |
| :--- | :---: | :--- | :--- | :--- |
| `api-gateway` | `8080` | Enrutamiento centralizado, validación JWT perimetral, CORS único y Swagger UI agregado | Spring Cloud Gateway, Redis (opcional) | Samuel |
| `auth-service` | `8081` | Registro, Login (JWT Access + Refresh), RBAC (4 roles + permisos) y gestión admin de roles | PostgreSQL (`auth_db`) + Flyway | Samuel |
| `trip-service` | `8082` | CRUD de viajes, presupuesto, colaboradores y actividades por día con `@PreAuthorize` | PostgreSQL (`trip_db`) + Flyway | Samuel (Core/Colab) & Andrés (Actividades) |
| `external-provider-service` | `8083` | Clima (Open-Meteo) y divisas (Frankfurter) con caché Redis y fallback Resilience4j | Redis + Resilience4j | Andrés |

## Arquitectura Hexagonal (Regla de Dependencias)

Cada microservicio sigue estrictamente el patrón **Ports & Adapters** dentro de su paquete raíz `com.travelplanner.<servicio>`:

```text
com.travelplanner.<servicio>
├── domain/                       # Núcleo puro (CERO dependencias de Spring, JPA o Jackson)
│   ├── model/                    # Entidades de dominio, Value Objects y reglas de negocio
│   ├── exception/                # Excepciones semánticas del dominio
│   └── port/
│       ├── in/                   # Puertos de entrada (interfaces de Casos de Uso)
│       └── out/                  # Puertos de salida (repositorios, seguridad, clientes externos, caché)
├── application/                  # Orquestación de casos de uso (depende SOLO de domain)
│   ├── dto/                      # Comandos, consultas y resultados de aplicación
│   └── usecase/                  # Implementaciones de domain.port.in
└── infrastructure/               # Adaptadores técnicos y frameworks (depende de domain y application)
    ├── adapter/
    │   ├── in/                   # Adaptadores primarios (REST controllers, filtros, RFC 7807 ProblemDetail)
    │   └── out/                  # Adaptadores secundarios (JPA/Flyway, BCrypt/JWT, RestClient, Redis)
    └── config/                   # Ensamblaje de beans Spring, seguridad, CORS/rutas, OpenAPI
```

> Las reglas de frontera hexagonal están protegidas automáticamente mediante pruebas de **ArchUnit** en cada módulo (`*HexagonalArchitectureTest`).

## Reglas Técnicas del Equipo

1. **CORS exclusivo en `api-gateway`**: Prohibido usar `@CrossOrigin` en controladores internos (`auth-service`, `trip-service`, `external-provider-service`).
2. **Errores RFC 7807**: Todos los servicios responden errores bajo el estándar `ProblemDetail` de Spring Boot 3.
3. **Database-per-Service**: `auth_db` y `trip_db` están completamente aisladas; nunca compartir tablas entre servicios.
4. **Cero secretos en Git**: Usar `.env` local basado en `.env.example`.
5. **Flujo Git**: Ramas por ticket (`feat/TRV-102-jwt-auth`, `feat/TRV-105-external-cache`) y *Conventional Commits*.

## Comandos Rápidos (Maven)

```bash
# Compilar y ejecutar pruebas (incluye verificación de Arquitectura Hexagonal con ArchUnit)
mvn test

# Compilar todo el proyecto sin ejecutar tests
mvn clean compile

# Compilar un módulo específico
mvn -pl auth-service test
```
