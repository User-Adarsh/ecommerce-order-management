# E-Commerce Order Management System

**Adarsh M M** · Java 25 · Spring Boot 4.0.7 · Spring Cloud 2025.1.2 · MySQL

A customer can order a single product, check order history and cancel an order. Order Service obtains the buyer ID from a JWT, retrieves the price from Product Service and reserves stock through Inventory Service. The portfolio API playground is a separate, browser-only simulation.

## Architecture

```mermaid
flowchart TD
  P[Postman] --> G[API Gateway 8080]
  G -. discovery .-> E[Eureka 8761]
  G --> A[Auth 8081]
  G --> C[Product 8082]
  G --> I[Inventory 8083]
  G --> O[Order 8084]
  O -->|Read price| C
  O -->|Reserve or release| I
  A --> AD[(auth_db)]
  C --> CD[(product_db)]
  I --> ID[(inventory_db)]
  O --> OD[(order_db)]
```

## Local setup

Install JDK 25, Maven or IntelliJ bundled Maven, MySQL Server and an HTTP client such as Postman. Open the repository root and link the six module POM files in IntelliJ.

For a fresh local database, run this example as an administrator after replacing the placeholder. Repeat for auth, inventory and order by changing the product prefix in both schema and account names. Reuse existing accounts if present.

```sql
CREATE DATABASE IF NOT EXISTS product_db;
CREATE USER 'product_user'@'localhost' IDENTIFIED BY '<local-secret>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
ON product_db.* TO 'product_user'@'localhost';
```

Generate a local signing key once in PowerShell. Keep it private.

```powershell
$k = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($k)
[Convert]::ToBase64String($k)
$rng.Dispose()
```

| Module | Environment variables |
|---|---|
| discovery-server | None |
| api-gateway | JWT_SECRET |
| auth-service | JWT_SECRET, AUTH_DB_PASSWORD |
| product-service | JWT_SECRET, PRODUCT_DB_PASSWORD |
| inventory-service | JWT_SECRET, INVENTORY_DB_PASSWORD |
| order-service | JWT_SECRET, ORDER_DB_PASSWORD |

Use the same JWT_SECRET in all five clients. Set separate database passwords in local run configurations. Keep credentials out of Git. Hibernate updates the local schema during development.

Start MySQL on 3306 and run DiscoveryServerApplication. Start AuthServiceApplication, ProductServiceApplication, InventoryServiceApplication, OrderServiceApplication and ApiGatewayApplication. Check [Eureka](http://localhost:8761) for five registered clients. An IntelliJ Compound configuration can start all six in parallel. Allow time for registration.

## API

Base URL `http://localhost:8080/api/v1`. Use JSON request bodies and `Authorization: Bearer <token>` for protected endpoints. In inventory routes, id means product ID.

Method|Path under /api/v1|Access and expected success
---|---|---
POST|/auth/register|Public • 201
POST|/auth/login|Public • 200 and token
GET|/auth/me|Bearer token • 200
GET|/products|USER or ADMIN • 200
GET|/products/{id}|USER or ADMIN • 200
GET|/products/search?keyword=phone|USER or ADMIN • 200
POST|/products|ADMIN • 201
PUT|/products/{id}|ADMIN • 200
DELETE|/products/{id}|ADMIN • 204

Method|Path under /api/v1|Access and expected success
---|---|---
POST|/inventory|ADMIN • 201
GET|/inventory/{id}|USER or ADMIN • 200
GET|/inventory/{id}/availability?quantity=2|USER or ADMIN • 200
POST|/inventory/{id}/stock|ADMIN • 200
POST|/inventory/reserve|ORDER_SERVICE • 200
POST|/inventory/release/{orderId}/{id}|ORDER_SERVICE • 200
POST|/inventory/reserve/batch|ORDER_SERVICE • 200
POST|/inventory/release/batch|ORDER_SERVICE • 200
POST|/orders|USER or ADMIN • 201
GET|/orders/{orderId}|Owner or ADMIN • 200
GET|/orders/customer/{customerId}|Owner or ADMIN • 200
POST|/orders/{orderId}/retry|Owner or ADMIN • 200
PUT|/orders/{orderId}/cancel|Owner or ADMIN • 200

## Postman smoke test

1. POST /auth/register twice with different test accounts. Example body is `{"name":"Buyer","email":"buyer@example.com","password":"<local-test-password>"}`. Use admin@example.com for the second account.
2. On a private development database promote only the intended admin with `UPDATE auth_db.users SET role='ADMIN' WHERE email='admin@example.com';`. Login again after a role change.
3. POST /auth/login with email and password only. Keep the two tokens separate. User tokens expire after one hour.
4. With ADMIN, POST /products using `{"name":"Headphones","description":"Wireless","category":"Audio","price":1999}`. Use the returned ID everywhere below in place of 2.
5. With ADMIN, POST /inventory using `{"productId":2,"quantity":10}`.
6. With USER, POST /orders using `{"productId":2,"quantity":2}`. Expect 201, CONFIRMED, total 3998 and eight remaining units.
7. PUT /orders/{orderId}/cancel twice with the same buyer token. Expect ten available units after both calls.
8. Test missing authentication (401), unauthorized catalogue writes (403), invalid quantity (400), unknown product (404) and insufficient stock (409).

## Recovery and limitations

Inventory locks the stock row and stores a unique reservation per order and product. A timeout can leave a PENDING order. Retry with POST /orders/{orderId}/retry after Inventory recovers. Repeating POST /orders creates another order. The system has no automatic reconciliation or distributed transaction. The internal batch API is separate from single-product checkout.

Use local demo data only. Legacy manual customer IDs can overlap with registered users. The local HS256 configuration shares a signing key. Before public use, separate signing privileges, secure service credentials and Eureka, enable TLS, and add automated failure and access tests.
