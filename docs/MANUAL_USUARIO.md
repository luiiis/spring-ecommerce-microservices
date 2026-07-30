# Manual de Usuario - E-Commerce Microservices

## ¿Qué es este proyecto?

Sistema de e-commerce distribuido construido con 5 microservicios independientes usando Spring Cloud.
Cada servicio tiene su propia base de datos, se comunican de forma asíncrona via Kafka, y se
descubren automáticamente a través de Eureka. Un API Gateway unifica todos los endpoints en un
solo punto de entrada.

Este proyecto demuestra patrones reales de arquitectura de microservicios:
- Service Discovery (Eureka)
- API Gateway (Spring Cloud Gateway)
- Event-Driven Architecture (Kafka)
- Database per Service (PostgreSQL)
- Distributed Caching (Redis)
- Health Checks y métricas (Actuator + Prometheus)

---

## Arquitectura del sistema

```
                          ┌──────────────────────────────┐
                          │         CLIENTE              │
                          │  (Browser / cURL / Postman)  │
                          └──────────────┬───────────────┘
                                         │
                                         ▼
                          ┌──────────────────────────────┐
                          │       API GATEWAY            │
                          │        :8080                 │
                          └──────┬───────┬───────┬──────┘
                                 │       │       │
                    ┌────────────┘       │       └────────────┐
                    ▼                    ▼                    ▼
         ┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐
         │  USER SERVICE    │  │  ORDER SERVICE   │  │ PAYMENT SERVICE  │
         │     :8081        │  │     :8082        │  │     :8083        │
         └───┬─────────┬────┘  └───┬─────────┬───┘  └───┬─────────────┘
             │         │           │         │           │
             ▼         ▼           ▼         │           ▼
       ┌─────────┐ ┌───────┐ ┌─────────┐    │     ┌─────────┐
       │PostgreSQL│ │ Redis │ │PostgreSQL│    │     │PostgreSQL│
       │ users_db │ │ cache │ │orders_db │    │     │payments_db│
       └─────────┘ └───────┘ └─────────┘    │     └─────────┘
                                             │           ▲
                                             ▼           │
                                       ┌──────────┐     │
                                       │  KAFKA   │─────┘
                                       │  broker  │
                                       └────┬─────┘
                                            │
                                       ┌────┴─────┐
                                       │ZOOKEEPER │
                                       └──────────┘

         ┌──────────────────────────────────────────────────────────┐
         │              EUREKA DISCOVERY SERVER :8761                │
         │    (Todos los servicios se registran aquí)               │
         └──────────────────────────────────────────────────────────┘
```

---

## Servicios

| Servicio | Puerto | Responsabilidad | Base de datos |
|----------|--------|-----------------|---------------|
| Discovery Server | 8761 | Registro y descubrimiento de servicios (Eureka) | — |
| API Gateway | 8080 | Punto de entrada único, enrutamiento | — |
| User Service | 8081 | CRUD de usuarios, caché con Redis | PostgreSQL `users_db` |
| Order Service | 8082 | Gestión de pedidos, publicación de eventos | PostgreSQL `orders_db` |
| Payment Service | 8083 | Procesamiento de pagos, consumo de eventos | PostgreSQL `payments_db` |

---

## Tecnologías

| Tecnología | Uso en el proyecto |
|------------|-------------------|
| Spring Boot 3.3 | Framework base de cada microservicio |
| Spring Cloud Gateway | API Gateway - enruta peticiones al servicio correcto |
| Spring Cloud Netflix Eureka | Service Discovery - los servicios se encuentran entre sí |
| Apache Kafka | Mensajería asíncrona entre order-service y payment-service |
| PostgreSQL 16 | Base de datos relacional (una por servicio) |
| Redis 7 | Caché distribuida para user-service (TTL 5 min) |
| Docker & Docker Compose | Contenerización y orquestación local |
| Spring Boot Actuator | Health checks y métricas Prometheus |
| GitHub Actions | CI/CD - build y tests automatizados |
| JDK 21 | Versión de Java utilizada |

---

## Cómo se comunican los servicios

### Comunicación síncrona (HTTP REST)

```
Cliente → API Gateway (:8080) → Servicio destino
```

El Gateway recibe todas las peticiones y las enruta al servicio correcto basándose
en el path. Usa Eureka para descubrir las instancias disponibles.

- `/api/users/**` → user-service
- `/api/orders/**` → order-service
- `/api/payments/**` → payment-service

### Comunicación asíncrona (Kafka)

```
order-service → [Kafka topic: order-events] → payment-service
```

Cuando se crea un pedido, order-service publica un `OrderCreatedEvent` en Kafka.
payment-service escucha ese topic y procesa el pago automáticamente.
Esto desacopla los servicios: si payment-service está caído, procesará los eventos
pendientes cuando vuelva a levantarse.

---

## Flujo completo: crear un pedido

```
1. Cliente hace POST /api/orders via Gateway (:8080)
       │
2.     └──→ Gateway enruta a order-service (:8082)
                 │
3.               └──→ order-service valida y guarda el pedido en PostgreSQL (orders_db)
                           │
4.                         └──→ order-service publica OrderCreatedEvent a Kafka (topic: order-events)
                                     │
5.                                   └──→ payment-service consume el evento
                                               │
6.                                             └──→ payment-service crea un registro de pago en PostgreSQL (payments_db)
                                                         │
7.                                                       └──→ El pago queda como COMPLETED, el pedido como CONFIRMED
```

**Tiempo total:** < 2 segundos en condiciones normales.

---

## Flujo: consultar un usuario (con caché Redis)

```
1. GET /api/users/1 via Gateway (:8080)
       │
2.     └──→ Gateway enruta a user-service (:8081)
                 │
3.               └──→ user-service busca en Redis (key: "users::1")
                           │
                    ┌──────┴──────┐
                    │             │
              CACHE HIT      CACHE MISS
                    │             │
4a. Retorna        4b. Consulta PostgreSQL (users_db)
    directamente        │
    (~1ms)              └──→ Guarda resultado en Redis (TTL: 5 min)
                              │
                              └──→ Retorna al cliente
```

**Cache hit:** respuesta en ~1ms (desde memoria Redis).
**Cache miss:** respuesta en ~10-50ms (consulta DB + guarda en caché).
**TTL:** 5 minutos (300,000 ms). Después se invalida y la siguiente consulta va a DB.

---

## Estructura de carpetas

```
spring-ecommerce-microservices/
├── .github/
│   └── workflows/
│       └── ci.yml                  ← GitHub Actions CI pipeline
├── api-gateway/                    ← Enrutamiento de peticiones
│   ├── src/main/...
│   ├── Dockerfile
│   └── pom.xml
├── discovery-server/               ← Eureka Server
│   ├── src/main/...
│   ├── Dockerfile
│   └── pom.xml
├── user-service/                   ← CRUD usuarios + Redis cache
│   ├── src/main/java/.../
│   │   ├── config/CacheConfig.java
│   │   ├── controller/UserController.java
│   │   ├── dto/
│   │   ├── model/User.java
│   │   └── repository/UserRepository.java
│   ├── Dockerfile
│   └── pom.xml
├── order-service/                  ← Gestión pedidos + Kafka producer
│   ├── src/main/java/.../
│   │   ├── controller/OrderController.java
│   │   ├── dto/
│   │   ├── event/OrderCreatedEvent.java
│   │   ├── model/
│   │   ├── repository/OrderRepository.java
│   │   └── service/OrderService.java
│   ├── Dockerfile
│   └── pom.xml
├── payment-service/                ← Procesamiento pagos + Kafka consumer
│   ├── src/main/java/.../
│   │   ├── controller/PaymentController.java
│   │   ├── dto/
│   │   ├── listener/OrderEventListener.java
│   │   ├── model/
│   │   ├── repository/PaymentRepository.java
│   │   └── service/PaymentService.java
│   ├── Dockerfile
│   └── pom.xml
├── docs/
│   ├── API_DOCS.md
│   ├── ARQUITECTURA.md
│   └── MANUAL_USUARIO.md          ← Este archivo
├── docker-compose.yml              ← Orquestación de todos los contenedores
└── .gitignore
```

---

## Requisitos

- **JDK 21** (recomendado: Temurin/Adoptium)
- **Maven 3.9+**
- **Docker** y **Docker Compose** (v2)
- **~4 GB RAM libre** para todos los contenedores
- (Opcional) cURL o Postman para probar endpoints

---

## Cómo levantar TODO el sistema

```bash
# Desde la raíz del proyecto
docker-compose up --build
```

### ¿Qué pasa al ejecutar ese comando?

Docker Compose levanta **11 contenedores** en este orden:

1. **Zookeeper** — coordinador de Kafka
2. **Kafka** — broker de mensajería (espera a Zookeeper)
3. **Redis** — caché (healthcheck: redis-cli ping)
4. **PostgreSQL x3** — una instancia por servicio (users, orders, payments)
5. **Discovery Server (Eureka)** — espera healthcheck OK
6. **API Gateway** — espera a que Eureka esté healthy
7. **user-service** — espera a Eureka + PostgreSQL + Redis
8. **order-service** — espera a Eureka + PostgreSQL + Kafka
9. **payment-service** — espera a Eureka + PostgreSQL + Kafka

**Tiempo de arranque completo:** ~60-90 segundos.

Los servicios se van registrando en Eureka conforme arrancan. Después de ~30s
adicionales ya están todos visibles en el dashboard.

---

## Verificar que funciona

### 1. Eureka Dashboard
Abrir en el navegador:
```
http://localhost:8761
```
Deberías ver 4 servicios registrados: API-GATEWAY, USER-SERVICE, ORDER-SERVICE, PAYMENT-SERVICE.

### 2. Health check general
```bash
curl http://localhost:8080/actuator/health
```
Respuesta esperada: `{"status":"UP"}`

### 3. Listar usuarios (debería retornar array vacío inicialmente)
```bash
curl http://localhost:8080/api/users
```

### 4. Crear un usuario
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"name":"Juan Pérez","email":"juan@email.com","phone":"555-1234"}'
```

### 5. Consultar usuario (primera vez: DB, segunda: Redis cache)
```bash
curl http://localhost:8080/api/users/1
curl http://localhost:8080/api/users/1  # Esta viene de Redis
```

### 6. Crear un pedido (dispara evento Kafka → pago automático)
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"items":[{"productName":"Laptop","quantity":1,"unitPrice":999.99}]}'
```

### 7. Verificar que el pago se generó automáticamente
```bash
curl http://localhost:8080/api/payments/order/1
```

---

## Endpoints por servicio

### User Service (via Gateway :8080)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/users` | Listar todos los usuarios |
| GET | `/api/users/{id}` | Obtener usuario por ID (cached) |
| POST | `/api/users` | Crear usuario |
| DELETE | `/api/users/{id}` | Eliminar usuario |

**Ejemplo POST:**
```json
{
  "name": "María López",
  "email": "maria@email.com",
  "phone": "555-5678"
}
```

### Order Service (via Gateway :8080)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/orders` | Listar todos los pedidos |
| GET | `/api/orders/{id}` | Obtener pedido por ID |
| GET | `/api/orders/user/{userId}` | Pedidos de un usuario |
| POST | `/api/orders` | Crear pedido (publica evento Kafka) |
| PATCH | `/api/orders/{id}/status?status=X` | Actualizar estado |

**Ejemplo POST:**
```json
{
  "userId": 1,
  "items": [
    {"productName": "Teclado Mecánico", "quantity": 1, "unitPrice": 89.99},
    {"productName": "Mouse Gaming", "quantity": 2, "unitPrice": 45.00}
  ]
}
```

**Estados posibles:** PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED

### Payment Service (via Gateway :8080)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/payments` | Listar todos los pagos |
| GET | `/api/payments/order/{orderId}` | Pago de un pedido específico |

Los pagos se crean automáticamente cuando order-service publica un evento.
No hay endpoint POST porque el flujo es event-driven.

---

## Monitoreo

### Health checks
```bash
# Via Gateway
curl http://localhost:8080/actuator/health

# Directo a cada servicio
curl http://localhost:8081/actuator/health   # user-service
curl http://localhost:8082/actuator/health   # order-service
curl http://localhost:8083/actuator/health   # payment-service
```

### Métricas Prometheus
Cada servicio expone métricas en formato Prometheus:
```bash
curl http://localhost:8081/actuator/prometheus
curl http://localhost:8082/actuator/prometheus
curl http://localhost:8083/actuator/prometheus
```

Métricas útiles:
- `http_server_requests_seconds_count` — cantidad de requests
- `http_server_requests_seconds_sum` — tiempo total de respuesta
- `jvm_memory_used_bytes` — uso de memoria JVM
- `cache_gets_total{result="hit"}` — cache hits de Redis

### Redis
```bash
# Conectarse al contenedor Redis
docker exec -it <redis-container-id> redis-cli

# Ver todas las keys en caché
KEYS *

# Ver TTL de una key
TTL "users::1"

# Limpiar caché manualmente
FLUSHALL
```

### Info del servicio
```bash
curl http://localhost:8081/actuator/info
```

---

## Cómo detener

```bash
# Detener todos los contenedores (datos persistidos en volúmenes)
docker-compose down

# Detener Y borrar todos los datos (volúmenes PostgreSQL)
docker-compose down -v

# Ver logs de un servicio específico
docker-compose logs -f user-service
docker-compose logs -f order-service
```

---

## Solución de problemas

### Un servicio no aparece en Eureka
- **Esperar 30-60 segundos** después del arranque. Los servicios tardan en registrarse.
- Verificar logs: `docker-compose logs user-service`
- Asegurarse de que Eureka (discovery-server) arrancó primero y está healthy.

### Kafka no conecta
- Zookeeper debe estar corriendo antes que Kafka.
- Verificar: `docker-compose logs kafka`
- El error típico es "Connection refused to zookeeper:2181" → reiniciar con `docker-compose restart kafka`

### Redis no responde
- Verificar que el contenedor está corriendo: `docker-compose ps redis`
- Verificar puerto: `docker-compose logs redis`
- Test manual: `docker exec <redis-id> redis-cli ping` → debe responder "PONG"
- Si user-service no puede conectar, verificar la variable `SPRING_DATA_REDIS_HOST=redis`

### Error "Connection refused" al crear pedido
- order-service necesita que Kafka esté disponible para publicar eventos.
- Verificar que el broker está listo: `docker-compose logs kafka | grep "started"`

### Puerto ya en uso
- Detener todo: `docker-compose down`
- Verificar qué usa el puerto: `netstat -ano | findstr :8080`
- Matar el proceso o cambiar el puerto en docker-compose.yml

### Out of Memory
- El sistema completo usa ~3-4 GB de RAM.
- Cerrar aplicaciones innecesarias o aumentar memoria de Docker Desktop.

---

## Decisiones técnicas

### ¿Por qué Eureka como Service Discovery?
Spring Cloud Netflix Eureka es el estándar de facto para Service Discovery en el ecosistema
Spring. Es maduro, bien documentado, y se integra nativamente con Spring Cloud Gateway
para load balancing automático.

### ¿Por qué Kafka y no RabbitMQ?
Kafka es superior para event-driven architectures donde necesitas:
- Persistencia de eventos (los mensajes se guardan en disco)
- Replay de eventos (puedes re-procesar desde un offset anterior)
- Alto throughput (millones de mensajes/segundo)
- Consumer groups (múltiples instancias del mismo servicio procesando en paralelo)

Para un e-commerce real donde los eventos de pedidos son críticos y no pueden perderse,
Kafka es la elección correcta.

### ¿Por qué una base de datos por servicio?
Es el patrón fundamental de microservicios. Cada servicio:
- Es dueño de sus datos (no comparte schema)
- Puede escalar independientemente
- Puede cambiar su DB sin afectar otros servicios
- No tiene acoplamiento a nivel de datos

### ¿Por qué Redis solo en user-service?
Los usuarios se consultan frecuentemente y cambian poco. Redis como caché:
- Reduce latencia de ~30ms a ~1ms en lecturas
- Reduce carga en PostgreSQL
- TTL de 5 minutos balancea frescura vs. performance

Los pedidos y pagos cambian constantemente, por lo que cachearlos sería contraproducente
(alta tasa de invalidación).

### ¿Por qué Spring Cloud Gateway?
- Punto de entrada único (simplifica CORS, auth, rate limiting)
- Load balancing automático con Eureka
- Filtros para logging, headers, circuit breakers
- Configuración declarativa simple

---

## CI/CD

El proyecto incluye un pipeline de GitHub Actions (`.github/workflows/ci.yml`) que se
ejecuta automáticamente en cada push a `main`:

```
Push a main → GitHub Actions:
  ├── Build discovery-server    ─┐
  ├── Build api-gateway         ─┤
  ├── Build user-service        ─┼── En paralelo (matrix strategy)
  ├── Build order-service       ─┤
  └── Build payment-service     ─┘
       │
       └── Cada uno: mvn clean verify (compila + tests)
```

Si algún servicio falla el build o los tests, el pipeline se marca como fallido
y se notifica en el PR/commit.

---

## Puertos resumen

| Componente | Puerto host | Puerto interno |
|-----------|------------|---------------|
| API Gateway | 8080 | 8080 |
| User Service | 8081 | 8081 |
| Order Service | 8082 | 8082 |
| Payment Service | 8083 | 8083 |
| Eureka | 8761 | 8761 |
| PostgreSQL (users) | 5433 | 5432 |
| PostgreSQL (orders) | 5434 | 5432 |
| PostgreSQL (payments) | 5435 | 5432 |
| Kafka | 9092 | 9092 |
| Redis | 6379 | 6379 |
| Zookeeper | — | 2181 |

---

## Próximos pasos (roadmap)

- [ ] Agregar Spring Security + JWT para autenticación
- [ ] Configurar Grafana + Prometheus para dashboards de monitoreo
- [ ] Implementar Circuit Breaker (Resilience4j) en comunicación entre servicios
- [ ] Agregar product-service con catálogo de productos
- [ ] Configurar deployment en Kubernetes (Helm charts)
- [ ] Agregar distributed tracing con Zipkin/Micrometer
