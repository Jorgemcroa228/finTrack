# Stack tecnológico

> Toda dependencia de esta lista queda **pendiente de aprobación** hasta que se
> revise este documento (regla de AGENTS.md: no agregar dependencias sin preguntar).

## Base de datos
| Tecnología | Uso |
|------------|-----|
| MySQL 8 (instalación local) | Base de datos persistente. Los datos sobreviven a reinicios del backend. |
| Flyway | Migraciones versionadas del esquema (`db/migration/V1__...sql`). El esquema nunca lo genera ni lo borra Hibernate. |

## Backend (`/backend`)
| Tecnología | Uso |
|------------|-----|
| Java 21 (LTS) | Lenguaje. |
| Spring Boot 3 | Framework de la API REST. |
| Maven (con wrapper `mvnw`) | Build y dependencias. |
| spring-boot-starter-web | Controladores REST, JSON. |
| spring-boot-starter-data-jpa + mysql-connector-j | Acceso a MySQL. |
| spring-boot-starter-validation | Validación de los datos de entrada. |
| spring-boot-starter-security | CORS, protección de rutas y `BCryptPasswordEncoder` para las contraseñas. |
| spring-boot-starter-oauth2-resource-server | Emitir y validar JWT (HS256) sin librerías externas adicionales. |
| spring-boot-starter-test (JUnit 5, Mockito, MockMvc) + spring-security-test | Pruebas unitarias. |

Puerto: **3000** (`server.port=3000`). Prefijo de rutas: `/api`.

## Frontend (`/frontend`)
| Tecnología | Uso |
|------------|-----|
| Angular (última estable, componentes standalone, sin SSR) | Framework. |
| TypeScript | Lenguaje. |
| Vite (vía el builder `@angular/build` del Angular CLI) | Servidor de desarrollo y build. No se configura Vite a mano. |
| GSAP | Animaciones de la interfaz. |
| Runner de pruebas por defecto del Angular CLI (`ng test`) | Pruebas unitarias. |

Puerto: **4200**. URL de la API: `http://localhost:3000/api` (definida en `environment.ts`).

## Comandos
| Acción | Comando |
|--------|---------|
| Levantar backend | `cd backend && ./mvnw spring-boot:run` |
| Pruebas backend | `cd backend && ./mvnw test` |
| Levantar frontend | `cd frontend && npm start` |
| Pruebas frontend | `cd frontend && ng test` |

## Requisitos de la máquina
- JDK 21, Node.js LTS, Angular CLI, MySQL 8 en `localhost:3306`.
