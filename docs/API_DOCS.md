# Documentación de API - Spring E-Commerce Microservices

Base URL: `http://localhost:8080`

Todos los endpoints son accesibles a través del API Gateway.

---

## User Service (`/api/users`)

### Listar todos los usuarios
```
GET /api/users
```
Respuesta: `200 OK` - Array de usuarios

### Obtener usuario por ID
```
GET /api/users/{id}
```
Respuesta: `200 OK` - Usuario encontrado | `404 Not Found`

### Crear usuario
```
POST /api/users
Content-Type: application/json

{
  "name": "Juan Pérez",
  "email": "juan@email.com",
  "phone": "555-1234"
}
```
Respuesta: `201 Created` - Usuario creado

### Eliminar usuario
```
DELETE /api/users/{id}
```
Respuesta: `204 No Content`

---

## Order Service (`/api/orders`)

### Listar todos los pedidos
```
GET /api/orders
```
Respuesta: `200 OK` - Array de pedidos

### Obtener pedido por ID
```
GET /api/orders/{id}
```
Respuesta: `200 OK` - Pedido encontrado | `404 Not Found`

### Obtener pedidos por usuario
```
GET /api/orders/user/{userId}
```
Respuesta: `200 OK` - Array de pedidos del usuario

### Crear pedido
```
POST /api/orders
Content-Type: application/json

{
  "userId": 1,
  "items": [
    {
      "productName": "Laptop Gaming",
      "quantity": 1,
      "unitPrice": 1299.99
    },
    {
      "productName": "Mouse Inalámbrico",
      "quantity": 2,
      "unitPrice": 29.99
    }
  ]
}
```
Respuesta: `201 Created` - Pedido creado (status: PENDING)

### Actualizar estado del pedido
```
PATCH /api/orders/{id}/status?status=CONFIRMED
```
Valores válidos: `PENDING`, `CONFIRMED`, `SHIPPED`, `DELIVERED`, `CANCELLED`

Respuesta: `200 OK` - Pedido actualizado

---

## Payment Service (`/api/payments`)

### Listar todos los pagos
```
GET /api/payments
```
Respuesta: `200 OK` - Array de pagos

### Obtener pago por ID de pedido
```
GET /api/payments/order/{orderId}
```
Respuesta: `200 OK` - Pago encontrado | `404 Not Found`

---

## Modelos de Respuesta

### UserResponse
```json
{
  "id": 1,
  "name": "Juan Pérez",
  "email": "juan@email.com",
  "phone": "555-1234",
  "createdAt": "2024-01-15T10:30:00Z"
}
```

### OrderResponse
```json
{
  "id": 1,
  "userId": 1,
  "items": [
    {
      "productName": "Laptop Gaming",
      "quantity": 1,
      "unitPrice": 1299.99
    }
  ],
  "status": "PENDING",
  "total": 1299.99,
  "createdAt": "2024-01-15T10:35:00Z"
}
```

### PaymentResponse
```json
{
  "id": 1,
  "orderId": 1,
  "amount": 1299.99,
  "status": "COMPLETED",
  "transactionId": "TXN-a1b2c3d4",
  "processedAt": "2024-01-15T10:35:05Z"
}
```
