# Plataforma de venta de entradas · Cloud Native (EFT S9)

CDY2204 Desarrollo Cloud Native · Evaluación Final Transversal · Giovanni Bencini

Plataforma para vender entradas a eventos: se muestran y agregan eventos (nombre, fecha, precio), el cliente elige un
evento y una cantidad y recibe un **resumen** (evento, número de entradas, precio unitario y total) y sus **tickets en PDF**.

## Arquitectura

```
Navegador (frontend) ──login──► Azure AD (Microsoft Entra ID)
        │ token JWT                      ▲ roles GESTOR / DESCARGA (App roles)
        ▼                                │
  AWS API Gateway (HTTP API) ── authorizer JWT de Azure AD ── 20 rutas registradas
        │
        ▼ http://<EC2>:8082                                     (EC2 · red Docker "tickets-net")
 ┌──────────────────────── bff-service :8082 (Spring Boot + Spring Security) ────────────────────────┐
 │  sirve el frontend (/app) · orquesta compras · PRODUCTOR y CONSUMIDOR de RabbitMQ                 │
 └───────┬───────────────────────────────┬─────────────────────────────────────┬────────────────────┘
         │ REST + mismo token            │ REST + mismo token                  │ AMQP
         ▼                               ▼                                     ▼
  eventos-service :8081          tickets-service :8080              RabbitMQ (contenedor Docker)
  catálogo + compras             PDF → EFS → S3 (carpetas           COLA 1  tickets.cola1
  (RDS PostgreSQL)               evento/usuario) · (RDS)              └─ DLX ─► COLA 2 tickets.cola2.errores
                                                                     consumidor ──► tabla mensajes_cola (RDS)
```

* **Solo el BFF está expuesto** (puerto 8082). `eventos-service` y `tickets-service` no publican puertos: únicamente el BFF
  los alcanza dentro de la red Docker.
* **Seguridad en profundidad**: el API Gateway valida el token (emisor y audiencia); el BFF y cada microservicio vuelven a
  validar el JWT con **Spring Security** y aplican los roles. El BFF reenvía el mismo token a los servicios internos.
* **Identity as a Service**: Azure AD. El frontend inicia sesión con MSAL (Authorization Code + PKCE); Postman usa
  client credentials. Dos roles (App roles): `GESTOR` y `DESCARGA`.

| Microservicio | Puerto | Responsabilidad | Tablas |
|---|---|---|---|
| `bff-service` | 8082 | Único punto de entrada; orquesta compras; productor/consumidor de colas; frontend | `mensajes_cola` |
| `eventos-service` | 8081 | Catálogo de eventos y compras (cantidad, precio unitario, total) | `eventos`, `compras` |
| `tickets-service` | 8080 | Genera el PDF (EFS), lo sube a S3, descargas, estadísticas | `tickets` |

## Flujo de una compra (`POST /bff/compras`)
1. **eventos-service** registra la compra y descuenta las entradas → resumen con cantidad, precio unitario y total.
2. **tickets-service** genera un ticket (PDF en EFS + subida a S3 en `evento/usuario/ticketNNNNN.pdf`) por cada entrada.
3. El **BFF publica el mensaje** de la compra en la **cola 1**. Si el envío falla, el mensaje va a la **cola 2** (errores)
   con el motivo y la compra no se cae. Si falla la generación de tickets, la compra se deshace (compensación).
4. `POST /bff/queue/consume` (**consumidor**) saca mensajes de la cola 1 y los guarda en la tabla `mensajes_cola` de la
   base relacional en la nube (RDS). Un mensaje que no se puede procesar se rechaza y RabbitMQ lo manda a la cola 2.

## Roles
| Rol | Endpoints permitidos |
|---|---|
| `DESCARGA` | solo `GET /bff/tickets/{id}/download`, `/bff/tickets/user/{userId}/download`, `/bff/tickets/event/{eventId}/download` |
| `GESTOR` | el resto de `/bff/**` (eventos, compras, tickets, colas, estadísticas) |

## Endpoints del BFF (todos registrados en el API Gateway)
`/bff/eventos` (GET, POST) · `/bff/eventos/{id}` · `/bff/eventos/{id}/stats` · `/bff/compras` (POST **productor**, GET) ·
`/bff/compras/{id}` · `/bff/tickets` · `/bff/tickets/{id}` (GET, PUT, DELETE) · `/bff/tickets/{id}/upload` ·
descargas `/bff/tickets/{id}/download`, `/user/{userId}/download`, `/event/{eventId}/download` ·
`/bff/queue/consume` (POST **consumidor**) · `/bff/queue/status` · `/bff/queue/errors` · `/bff/queue/saved` ·
frontend `GET /app/index.html`.
Importar `api-gateway/api-eventos-eft-openapi.json` en API Gateway crea las 20 rutas con el authorizer de Azure AD.

## Base de datos
Base relacional persistente en la nube: **Amazon RDS PostgreSQL** (`eftdb`). Scripts en `sql/`:
`01_crear_base_postgres.sql`, `02_esquema_postgres.sql`, `03_datos_iniciales_postgres.sql`,
`04_consultas_de_verificacion.sql` y la variante `sql/oracle/01_esquema_oracle.sql` (el proyecto incluye el driver de
Oracle: cambiar de motor solo requiere `DB_URL`, `DB_USER` y `DB_PASSWORD`). Los servicios también crean las tablas solos (JPA).

## Variables de entorno
| Variable | Servicios | Uso |
|---|---|---|
| `JWT_ISSUER`, `JWT_AUDIENCE`, `JWT_ROLE_CLAIMS` | todos | validación del token de Azure AD (`roles` por defecto) |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | todos | RDS, p. ej. `jdbc:postgresql://<endpoint>:5432/eftdb` (sin `DB_URL` usan H2 local) |
| `RABBITMQ_HOST/PORT/USER/PASSWORD` | bff | conexión a RabbitMQ |
| `TICKETS_URL`, `EVENTOS_URL` | bff | URL internas de los microservicios |
| `AZURE_TENANT_ID`, `SPA_CLIENT_ID` | bff | datos públicos para el login del frontend |
| `S3_BUCKET`, `AWS_REGION` | tickets | bucket de S3 |

## CI/CD (GitHub Actions → Docker Hub → EC2)
`.github/workflows/deploy.yml`: `mvn verify` de los tres servicios → build y push de las tres imágenes
(`<usuario>/eft-<servicio>`) → despliegue por SSH en la EC2 (RabbitMQ + los 3 contenedores) y verificación de salud.
Secrets requeridos: `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`, `EC2_HOST`, `EC2_USER`, `EC2_SSH_KEY`, `S3_BUCKET`,
`AWS_REGION`, `JWT_ISSUER`, `JWT_AUDIENCE`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`,
`AZURE_TENANT_ID`, `SPA_CLIENT_ID`.

## Ejecutar y probar
* Local: copiar `.env.example` a `.env` y `docker compose up -d --build` (BFF en `http://localhost:8082/app/index.html`).
* Pruebas: `mvn verify` en la raíz (JUnit + MockMvc: seguridad por rol, orquestación, productor y consumidor de la cola).
* Postman: `postman/CDY2204_EFT_S9_Postman_Collection.json` (completar variables; no guardar secretos en Git).
