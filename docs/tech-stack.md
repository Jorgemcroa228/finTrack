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
| Java 17 (LTS) | Lenguaje (la versión instalada en la máquina). |
| Spring Boot 4.2 | Framework de la API REST. |
| Maven (con wrapper `mvnw`) | Build y dependencias. |
| spring-boot-starter-webmvc | Controladores REST, JSON. |
| spring-boot-starter-data-jpa + mysql-connector-j + flyway-mysql | Acceso a MySQL y migraciones. |
| spring-boot-starter-validation | Validación de los datos de entrada. |
| spring-boot-starter-security | CORS, protección de rutas y `BCryptPasswordEncoder` para las contraseñas. |
| spring-boot-starter-security-oauth2-resource-server | Emitir y validar JWT (HS256) sin librerías externas adicionales. |
| Starters `*-test` de Spring Boot 4 (JUnit, Mockito, MockMvc, AssertJ) | Pruebas unitarias. |

Puerto: **3000** (`server.port=3000`). Prefijo de rutas: `/api`.

## Frontend (`/frontend`)
| Tecnología | Uso |
|------------|-----|
| Angular 22 (componentes standalone, sin SSR, sin zone.js) | Framework. |
| TypeScript | Lenguaje. |
| Vite (vía el builder `@angular/build` del Angular CLI) | Servidor de desarrollo y build. No se configura Vite a mano. |
| GSAP | Animaciones de la interfaz. |
| Vitest + jsdom (runner por defecto de Angular 22, vía `ng test`) | Pruebas unitarias. |

Puerto: **4200**. URL de la API: `http://localhost:3000/api` (definida en `environment.ts`).

## Agente IA (`/ai-agent`, spec 012)
| Tecnología | Uso |
|------------|-----|
| Python 3.13 | Lenguaje. |
| LangChain (`langchain`, `langchain-google-genai`) | Agente con herramientas y salida estructurada sobre Gemini (`gemini-2.5-flash`). Reemplaza a CrewAI (spec 010). |
| FastAPI + Uvicorn | Servicio HTTP `POST /chat`. Puerto **8000**. |
| python-dotenv | Leer `ai-agent/.env`. |
| pytest + httpx | Pruebas unitarias (`httpx` lo usa el `TestClient` de FastAPI). |

## Comandos
| Acción | Comando |
|--------|---------|
| Levantar backend | `cd backend && ./mvnw spring-boot:run` |
| Pruebas backend | `cd backend && ./mvnw test` |
| Levantar frontend | `cd frontend && npm start` |
| Pruebas frontend | `cd frontend && ng test` |

## Requisitos de la máquina
- JDK 17+, Node.js, Angular CLI, MySQL 8 en `localhost:3306`.
