# payment-gateway-cip

A Payment Gateway Service built with Spring Boot. Channels (mobile banking,
internet banking, ATM) send payment requests. The gateway debits the customer's
account at Core Banking and, if that succeeds, forwards the payment to a Biller
Aggregator, stores the result and returns it to the channel.

## Tech stack
Java 21, Spring Boot 4.2, Spring Security (OAuth2 resource server, JWT/HS256),
Spring Data JPA (Hibernate), PostgreSQL 16, Flyway, OpenFeign, springdoc-openapi (Swagger UI)
JUnit 5, Mockito, Testcontainers, JaCoCo.

## Architecture
Layered: `controller` -> `service` -> `repository`. Core Banking and the Biller
are called through Feign clients (`client` package). Entities never leave the
service layer; the API uses DTOs.

### Sequence diagram
```mermaid
sequenceDiagram
    participant C as Channel
    participant G as Payment Gateway
    participant DB as PostgreSQL
    participant CB as Core Banking
    participant B as Biller Aggregator

    C->>G: POST /api/payments (Bearer JWT)
    G->>G: Validate JWT and request
    G->>DB: Check orderId, save PENDING
    G->>CB: POST /api/corebank/debit
    alt debit failed or error
        CB-->>G: FAILED / error
        G->>DB: Update status FAILED
        G-->>C: FAILED + message
    else debit OK
        CB-->>G: SUCCESS + corebankReference
        G->>B: POST /api/biller/pay
        alt biller failed or error
            B-->>G: FAILED / error
            G->>DB: Update FAILED (keep corebank reference)
            G-->>C: FAILED + message
        else biller OK
            B-->>G: SUCCESS + billerReference
            G->>DB: Update SUCCESS + references
            G-->>C: SUCCESS
        end
    end
```

## Getting started
### Prerequisites
JDK 21, Docker (Desktop or Engine).

### 1. Configure
`cp .env.example .env` (PowerShell: `Copy-Item .env.example .env`)

### 2. Start the database
`docker compose up -d` starts PostgreSQL from `docker-compose.yml`.
It is published on port **5433**.

### 3. Run the application
`./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`)

The defaults in `application.yml` match `.env.example`, so no environment
variables need to be exported for a local run.

### 4. Try it
```bash
# get a token (demo client, see .env.example)
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{"clientId":"mobile-banking","clientSecret":"demo-secret"}'

# create a payment
curl -X POST http://localhost:8080/api/payments \
  -H "Authorization: Bearer <access_token>" \
  -H "Content-Type: application/json" \
  -d '{"orderId":"INV-12345","channel":"MOBILE_BANKING","amount":250000,
       "account":"1234567890","paymentMethod":"VIRTUAL_ACCOUNT"}'
```
**Using Windows PowerShell:**
```powershell
$token = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/token `
  -ContentType "application/json" `
  -Body '{"clientId":"mobile-banking","clientSecret":"demo-secret"}').access_token

Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/payments `
  -Headers @{ Authorization = "Bearer $token" } `
  -ContentType "application/json" `
  -Body '{"orderId":"INV-12345","channel":"MOBILE_BANKING","amount":250000,"account":"1234567890","paymentMethod":"VIRTUAL_ACCOUNT"}'
```

**Interactive API documentation (Swagger UI)**
<br>
http://localhost:8080/swagger-ui/index.html. Call POST /api/auth/token, click Authorize, and paste the token.

## API
| Method | Path | Auth | Description |
|---|---|---|---|
| POST | /api/auth/token | none | Demo token endpoint |
| POST | /api/payments | JWT | Create a payment |
| GET | /api/payments/{id} | JWT | Get a transaction |
| POST | /api/corebank/debit | none | Simulated core banking debit (mock) |
| POST | /api/biller/pay | none | Simulated biller payment (mock) |

<br><br>

### POST /api/auth/token
**200 OK**
```json
{
    "access_token": "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJwYXltZW50LWdhdGV3YXktY2lwIiwic3ViIjoibW9iaWxlLWJhbmtpbmciLCJleHAiOjE3OTYxOTE5ODcsImlhdCI6MTc5NjE4ODM4N30.5XTLIk6zfdlrSao2OVUs-yi17oPmL7Gh1s28o38Pjds",
    "token_type": "Bearer"
}
```

### POST /api/payments
**201 Created**
```json
{
    "transactionId": "TX9b689fa4-afb7-4596-93e2-1c1a0129dc42",
    "orderId": "INV-1011",
    "status": "SUCCESS",
    "corebankReference": "CB1796190039775",
    "billerReference": "BILLER1796190039830"
}
```

**201 Created**
```json
{
    "transactionId": "TX4aa2b036-5c2e-48f0-975e-61da4fac9b4d",
    "orderId": "INV-2011",
    "status": "FAILED",
    "message": "Insufficient balance"
}
```

**400 Bad Request**
```json
{
    "timestamp": "2026-12-02T07:13:56.618917800Z",
    "status": 400,
    "error": "Bad Request",
    "message": "Validation failed",
    "path": "/api/payments",
    "fieldErrors": {
        "amount": "must be greater than 0"
    }
}
```

**401 Unauthorized**
```json
{
    "timestamp": "2026-12-02T05:28:38.564510300Z",
    "status": 401,
    "error": "Unauthorized",
    "message": "Authentication required: missing, invalid, or expired token"
}
```

### GET /api/payments/{id}
**200 OK**
```json
{
    "transactionId": "TX057902a9-1afa-47b9-b9ae-2fb0e8294d97",
    "orderId": "INV-12344",
    "status": "PENDING"
}
```

**401 Unauthorized**
```json
{
    "timestamp": "2026-12-02T05:28:38.564510300Z",
    "status": 401,
    "error": "Unauthorized",
    "message": "Authentication required: missing, invalid, or expired token"
}
```

**404 Not Found**
```json
{
    "timestamp": "2026-12-02T07:43:05.557300500Z",
    "status": 404,
    "error": "Not Found",
    "message": "Transaction not found: 057902a9-1afa-47b9-b9ae-2fb0e8294d92",
    "path": "/api/payments/057902a9-1afa-47b9-b9ae-2fb0e8294d92"
}
```

### POST /api/corebank/debit

**Request**
```json
{
    "account":"1234567890",
    "amount":250000
}
```
**200 OK**
```json
{
    "corebankReference": "CB1796191075613",
    "status": "SUCCESS"
}
```

**Request**
```json
{
    "account":"1234567890",
    "amount":600000
}
```
**200 OK**
```json
{
    "status": "FAILED",
    "message": "Insufficient balance"
}
```

**Request**
```json
{
    "account":"1234567890",
    "amount": -5
}
```
**200 OK**
```json
{
    "status": "FAILED",
    "message": "Invalid amount"
}
```


### POST /api/biller/pay
**Request**
```json
{
    "orderId":"INV-1001",
    "amount":250000,
    "paymentMethod":"VA"
}
```
**200 OK**
```json
{
    "billerReference": "BILLER1796195034713",
    "status": "SUCCESS"
}
```

**Request**
```json
{
    "orderId":"INV-1001-FAIL",
    "amount":250000,
    "paymentMethod":"VA"
}
```
**200 OK**
```json
{
    "status": "FAILED",
    "message": "Biller rejected the payment"
}
```

**Request**
```json
{
    "orderId":"INV-1001-ERROR",
    "amount":250000,
    "paymentMethod":"VA"
}
```
**500 Internal Server Error**
```json
{
    "timestamp": "2026-12-02T07:34:54.409067Z",
    "status": 500,
    "error": "Internal Server Error",
    "message": "Request could not be processed",
    "path": "/api/biller/pay"
}
```

| Status | Condition |
|---|---|
| 201 | Payment processed (SUCCESS or FAILED, see body) and also a repeated orderId |
| 400 | Validation error, malformed JSON, or invalid id |
| 401 | Missing, invalid, or expired token |
| 404 | Transaction not found |
| 409 | Data conflict, such as a concurrent duplicate orderId |

## Simulated external systems
Core Banking and the Biller are simulated by mock endpoints inside this app
(`/api/corebank/debit`, `/api/biller/pay`, open without a token). Rules:

| System | Input | Result |
|---|---|---|
| Core Banking | amount <= 500000 | SUCCESS |
| Core Banking | amount > 500000 | FAILED, "Insufficient balance" |
| Core Banking | amount missing or <= 0 | FAILED, "Invalid amount" |
| Biller | orderId ends with `FAIL` | FAILED, "Biller rejected the payment" |
| Biller | orderId ends with `ERROR` | HTTP 500 (technical failure) |
| Biller | anything else | SUCCESS |

## Testing
Docker must be running (the integration test starts PostgreSQL with Testcontainers).

```bash
./mvnw verify        # Windows: mvnw.cmd verify
```

This runs the unit tests (service, controllers, mock endpoints, helpers) and an
end-to-end integration test (real PostgreSQL, JWT, and the Feign calls to the
mock endpoints). It then enforces a minimum of 70% line coverage with JaCoCo;
the build fails below that. Current line coverage is about 91%.

Coverage report: `target/site/jacoco/index.html`.
`./mvnw test` runs the tests without the coverage check.

## Assumptions and design decisions
- transactionId is "TX" plus the transaction's UUID primary key. GET /api/payments/{id} accepts that value or the bare UUID.
- `account` is part of the request body (needed for the debit call).
- `paymentMethod` `VIRTUAL_ACCOUNT` is sent to the biller as `VA`.
- A repeated `orderId` returns the existing transaction (idempotent), no second debit.
- A business or technical failure returns HTTP 201 with `"status":"FAILED"` and a `message`.
- The transaction is saved as `PENDING` first; only an explicit `SUCCESS` from a
  downstream system counts as success, anything else is treated as failure.
- No `@Transactional` around the external calls, so the audit row survives failures.
- Money uses `BigDecimal` / `NUMERIC(19,2)`.
- JWT: a demo token endpoint with an HS256 secret is used for this assessment.
  In production, an identity provider such as Keycloak would issue tokens and the
  gateway would only validate them.

## Known limitations / future improvements
- If the debit succeeds but the biller fails, the debit is not reversed. A real
  system would issue a reversal.
- A timeout from a downstream system ends as FAILED; a real system would keep
  PENDING and reconcile.
- A repeated orderId with a different body returns the original transaction unchanged; a stricter design would answer 409 when the payload differs.
- No retry or circuit breaker, and no Kafka events yet.
- The failure message is returned in the response but not stored.