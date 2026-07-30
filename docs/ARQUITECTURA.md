# Arquitectura - Spring E-Commerce Microservices

## Diagrama de Servicios

```
┌───────────────────────────────────────────────────────────────────┐
│                         CLIENTE (Browser/App)                      │
└────────────────────────────────┬──────────────────────────────────┘
                                 │ HTTP
                    ┌────────────▼────────────┐
                    │      API Gateway        │
                    │   (Spring Cloud Gateway) │
                    │       :8080             │
                    └────┬───────┬───────┬────┘
                         │       │       │
            ┌────────────▼┐  ┌──▼──────┐ ┌▼────────────┐
            │user-service │  │order-svc │ │payment-svc  │
            │   :8081     │  │  :8082   │ │   :8083     │
            └──────┬──────┘  └──┬───┬───┘ └──┬──────────┘
                   │            │   │        │
            ┌──────▼──┐   ┌────▼─┐ │   ┌────▼─────┐
            │PG Users │   │PG Ord│ │   │PG Payments│
            │  :5433  │   │:5434 │ │   │  :5435    │
            └─────────┘   └──────┘ │   └───────────┘
                                   │ Kafka (async)
                              ┌────▼────┐
                              │  Kafka  │──── topic: order-events
                              │  :9092  │
                              └─────────┘
```

## Patrón de Comunicación

### Comunicación Síncrona (REST)
- Cliente → Gateway → Servicios: todas las peticiones HTTP pasan por el Gateway
- El Gateway usa **service discovery** (Eureka) para resolver rutas con `lb://`
- Cada servicio expone endpoints REST estándar

### Comunicación Asíncrona (Kafka)
- **order-service** publica evento `OrderCreatedEvent` al topic `order-events`
- **payment-service** consume eventos y procesa pagos automáticamente
- Desacoplamiento total entre creación de pedido y procesamiento de pago

## Decisiones Técnicas

| Decisión | Justificación |
|----------|---------------|
| Eureka como service discovery | Integración nativa con Spring Cloud, dashboard visual |
| Spring Cloud Gateway | Reactivo, filtros, circuit breaker ready |
| PostgreSQL por servicio | Aislamiento de datos (Database per Service pattern) |
| Kafka para eventos | Desacoplamiento, resiliencia, escalabilidad |
| Docker Compose | Orquestación simple para desarrollo local |
| Java 21 | LTS más reciente, virtual threads disponibles |
| Records para DTOs | Inmutabilidad, código conciso, Java moderno |

## Flujo de un Pedido Completo

1. Cliente envía POST `/api/orders` al **API Gateway**
2. Gateway rutea a **order-service** via Eureka (`lb://order-service`)
3. **order-service** persiste el pedido con status `PENDING`
4. **order-service** publica `OrderCreatedEvent` al topic `order-events` de Kafka
5. **payment-service** consume el evento via `@KafkaListener`
6. **payment-service** crea un registro de pago con status `COMPLETED`
7. Cliente consulta GET `/api/payments/order/{orderId}` para ver el pago

## Patrones Implementados

- **API Gateway**: punto de entrada único, enrutamiento centralizado
- **Service Discovery**: registro y descubrimiento dinámico con Eureka
- **Database per Service**: cada microservicio tiene su propia base de datos
- **Event-Driven**: comunicación asíncrona con Kafka para operaciones no críticas
- **DTO Pattern**: records como objetos de transferencia inmutables
