# PayCore — Double-Entry Wallet & Payments Engine

PayCore is a production-inspired wallet and payments backend built using Spring Boot, designed around a double-entry ledger system that guarantees financial correctness under concurrency, retries, and system failures.

It models every financial operation as an immutable, auditable transaction composed of balanced debit and credit entries — ensuring the system always remains mathematically consistent.

##### One-Line Pitch

A double-entry wallet system where every transaction is idempotent, concurrency-safe, and audit-compliant, ensuring:

Total Debits = Total Credits (Always)

<div align="center">
  <h1>💰 Payment Wallet System</h1>
  <p><em>Robust, Idempotent, and Audit-Ready Money Movement Platform</em></p>
</div>

---

## 🛠️ Tech Stack

<div align="center">

| Category | Technology |
|----------|------------|
| **Language** | ![Java](https://img.shields.io/badge/Java-21-007396?style=flat-square&logo=java&logoColor=white) |
| **Framework** | ![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.x-6DB33F?style=flat-square&logo=spring-boot&logoColor=white) |
| **Security** | ![Spring Security](https://img.shields.io/badge/Spring_Security-JWT-6DB33F?style=flat-square&logo=spring-security&logoColor=white) |
| **Database** | ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-4169E1?style=flat-square&logo=postgresql&logoColor=white) |
| **ORM** | ![Hibernate](https://img.shields.io/badge/Hibernate-JPA-59666C?style=flat-square&logo=hibernate&logoColor=white) |
| **Migrations** | ![Flyway](https://img.shields.io/badge/Flyway-DB_Migrations-CC0200?style=flat-square&logo=flyway&logoColor=white) |
| **Container** | ![Docker](https://img.shields.io/badge/Docker-DB_Setup-2496ED?style=flat-square&logo=docker&logoColor=white) |

</div>

---

## 🧩 Core Features

### 🔐 Authentication & Security
- ✅ User registration & login with JWT
- ✅ Stateless authentication using Spring Security
- ✅ BCrypt password hashing for secure credential storage

---

### 💰 Wallet Management
- 📥 **Top-up** wallet functionality
- 🔄 **Transfer** money between users
- 🏪 **Merchant payments** with automatic commission handling
- ↩️ **Refunds** via reversal transactions

---

### 📒 Double-Entry Ledger System
Every transaction maintains:
- ➕ **Debit entry** (money leaves)
- ➖ **Credit entry** (money arrives)
- 🔒 **Append-only** (immutable) ledger
- ✅ Guarantees **financial correctness** and auditability

---

### 🧠 Idempotency System
> *"Exactly once" execution guaranteed*

- Prevents duplicate payments using `Idempotency-Key` header
- Handles retries and network failures gracefully
- Ensures safe re-submission of requests

---

### ⚡ Concurrency Safety
| Mechanism | Purpose |
|-----------|---------|
| **Pessimistic Locking** | `SELECT ... FOR UPDATE` to lock rows |
| **Ordered Locking** | Prevents deadlocks |
| **Optimistic Locking** | `@Version` as fallback safety layer |
| **Double-Spend Prevention** | Parallel requests handled safely |

---

### 📊 Audit & Validation
- 🔍 **System-wide balance validation endpoint**
- ✅ Ensures accounting equation:
  Total Debits = Total Credits = 0
- 📈 Real-time financial integrity checks

---

## 🏗️ Architecture Overview
### System Flow
```yaml
┌─────────────────────────────────────────────────────────────────┐
│ HTTP Request │
└─────────────────────────────────────────────────────────────────┘
│
▼
┌─────────────────────────────────────────────────────────────────┐
│ 🎯 CONTROLLER LAYER │
│ • Request validation & parsing │
│ • Response formatting │
│ • No business logic │
└─────────────────────────────────────────────────────────────────┘
│
▼
┌─────────────────────────────────────────────────────────────────┐
│ 🧠 TRANSACTION SERVICE │
│ • Idempotency key validation │
│ • Duplicate request prevention │
│ • Transaction orchestration │
└─────────────────────────────────────────────────────────────────┘
│
▼
┌─────────────────────────────────────────────────────────────────┐
│ ⚡ WALLET SERVICE │
│ • Core money movement logic │
│ • Balance management │
│ • Business rules enforcement │
└─────────────────────────────────────────────────────────────────┘
│
▼
┌─────────────────────────────────────────────────────────────────┐
│ 💾 POSTGRESQL │
│ • ACID-compliant persistence │
│ • Atomic operations │
│ • Data integrity enforcement │
└─────────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

| Layer | Responsibility | Key Features |
|-------|---------------|--------------|
| **Controller** | HTTP handling & validation | Input validation, Response formatting, Error handling |
| **TransactionService** | Idempotency layer | Idempotency-Key checking, Duplicate prevention, Retry handling |
| **WalletService** | Core business logic | Balance updates, Transfers, Payment processing |
| **PostgreSQL** | Data persistence | ACID guarantees, Row-level locking, Constraints |

### Key Design Principles

✅ Controllers are thin:    No business logic, just HTTP concerns
✅ Services enforce rules:  Business logic centralized in services
✅ Database enforces constraints:  Referential integrity, Unique constraints, Check constraints
### 📊 Data Model
Entity Relationship Diagram
```yaml
┌─────────────────┐     ┌─────────────────┐     ┌──────────────────────┐
│     users       │     │    accounts     │     │  ledger_entries      │
├─────────────────┤     ├─────────────────┤     ├──────────────────────┤
│ id (PK)         │────▶│ id (PK)         │◀────│ id (PK)              │
│ username        │     │ user_id (FK)    │     │ account_id (FK)      │
│ email           │     │ type            │     │ transaction_id (FK)  │
│ password_hash   │     │ balance         │     │ amount               │
│ created_at      │     │ currency        │     │ type (DEBIT/CREDIT)  │
│ updated_at      │     │ version (lock)  │     │ description          │
└─────────────────┘     │ created_at      │     │ created_at           │
                        │ updated_at      │     └──────────────────────┘
                        └─────────────────┘              │
                               │                         │
                               │                         │
                               ▼                         ▼
                        ┌─────────────────┐     ┌──────────────────────┐
                        │  transactions   │     │ idempotency_records  │
                        ├─────────────────┤     ├──────────────────────┤
                        │ id (PK)         │     │ id (PK)              │
                        │ source_account  │     │ idempotency_key (UK) │
                        │ target_account  │     │ transaction_id (FK)  │
                        │ amount          │     │ status               │
                        │ type            │     │ request_hash         │
                        │ status          │     │ created_at           │
                        │ reference_id    │     │ expires_at           │
                        │ created_at      │     └──────────────────────┘
                        │ updated_at      │
                        └─────────────────┘

```
## 📊 Table Details

### 👤 Users
- **Purpose:** Authentication & identity management

| Column | Type | Description |
|--------|------|-------------|
| `id` | UUID | Primary key |
| `username` | VARCHAR(50) | Unique username |
| `email` | VARCHAR(255) | User email address |
| `password_hash` | VARCHAR(255) | BCrypt hashed password |
| `created_at` | TIMESTAMP | Account creation time |
| `updated_at` | TIMESTAMP | Last update time |

---

### 💰 Accounts
- **Purpose:** Wallets for users + system accounts

| Column | Type | Description |
|--------|------|-------------|
| `id` | UUID | Primary key |
| `user_id` | UUID | Foreign key to users |
| `type` | ENUM | USER, EXTERNAL_CLEARING, PLATFORM_REVENUE |
| `balance` | DECIMAL(19,4) | Current account balance |
| `currency` | VARCHAR(3) | Currency code (USD, EUR, etc.) |
| `version` | INTEGER | Optimistic locking version |
| `created_at` | TIMESTAMP | Account creation time |
| `updated_at` | TIMESTAMP | Last update time |

**System Accounts:**
- `EXTERNAL_CLEARING` - External transaction settlement
- `PLATFORM_REVENUE` - Platform fees & commissions

---

### 📝 Transactions
- **Purpose:** Business-level event tracking

| Column | Type | Description |
|--------|------|-------------|
| `id` | UUID | Primary key |
| `source_account_id` | UUID | Source account reference |
| `target_account_id` | UUID | Target account reference |
| `amount` | DECIMAL(19,4) | Transaction amount |
| `type` | ENUM | TOPUP, TRANSFER, PAYMENT, REFUND |
| `status` | ENUM | PENDING, COMPLETED, FAILED |
| `reference_id` | VARCHAR(100) | External reference |
| `created_at` | TIMESTAMP | Transaction creation time |
| `updated_at` | TIMESTAMP | Last update time |

---

### 📒 Ledger Entries
- **Purpose:** Immutable double-entry records (source of truth)

| Column | Type | Description |
|--------|------|-------------|
| `id` | UUID | Primary key |
| `account_id` | UUID | Foreign key to accounts |
| `transaction_id` | UUID | Foreign key to transactions |
| `amount` | DECIMAL(19,4) | Entry amount |
| `type` | ENUM | DEBIT, CREDIT |
| `description` | TEXT | Entry description |
| `created_at` | TIMESTAMP | Entry creation time |

**Key Properties:**
- Append-only (immutable)
- Total debits = Total credits per transaction
- Complete audit trail

---

### 🔑 Idempotency Records
- **Purpose:** Ensures "exactly once" execution

| Column | Type | Description |
|--------|------|-------------|
| `id` | UUID | Primary key |
| `idempotency_key` | VARCHAR(255) | Unique key from client |
| `transaction_id` | UUID | Associated transaction |
| `status` | ENUM | PROCESSING, COMPLETED, FAILED |
| `request_hash` | VARCHAR(255) | Request payload hash |
| `created_at` | TIMESTAMP | Record creation time |
| `expires_at` | TIMESTAMP | Expiration time |

---

## 🔗 Constraint Summary

### Primary Keys
- `PRIMARY KEY (id)` ON ALL TABLES

### Foreign Keys
- `accounts.user_id` → `users.id`
- `ledger_entries.account_id` → `accounts.id`
- `ledger_entries.transaction_id` → `transactions.id`
- `idempotency_records.transaction_id` → `transactions.id`

### Unique Constraints
- `users.username` UNIQUE
- `users.email` UNIQUE
- `idempotency_records.idempotency_key` UNIQUE

### Check Constraints
- `accounts.balance >= 0`
- `transactions.amount > 0`
- `ledger_entries.amount > 0`

---

## 🔄 Database Migration Strategy

### Flyway Migrations
- `V1__initial_schema.sql` - Users & basic tables
- `V2__accounts_and_ledger.sql` - Accounts & ledger entries
- `V3__transactions.sql` - Transaction table
- `V4__idempotency.sql` - Idempotency support
- `V5__indexes_optimization.sql` - Performance indexes

---

## 🔒 Data Integrity Guarantees

| Guarantee | Implementation |
|-----------|---------------|
| **Atomicity** | Database transactions with `@Transactional` |
| **Consistency** | Foreign keys + Check constraints |
| **Isolation** | `READ_COMMITTED` + Row-level locks |
| **Durability** | Write-ahead logging (WAL) |

Technology Mapping
```yaml
┌─────────────────────────────────────────────────────────────────────────────┐
│                        TECHNOLOGY STACK MAPPING                             │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  ┌─────────────┐                                                           │
│  │   Java 21   │  ◄───  Core language                                     │
│  └─────────────┘                                                           │
│         │                                                                   │
│         ▼                                                                   │
│  ┌─────────────┐                                                           │
│  │ Spring Boot │  ◄───  Application framework                             │
│  └─────────────┘                                                           │
│         │                                                                   │
│         ▼                                                                   │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐                        │
│  │Spring Sec.  │  │  Hibernate  │  │   Flyway    │                        │
│  │   (JWT)     │  │   (JPA)    │  │ (Migrations)│                        │
│  └─────────────┘  └─────────────┘  └─────────────┘                        │
│         │                 │                 │                              │
│         └─────────────────┼─────────────────┘                              │
│                           ▼                                                │
│                  ┌─────────────┐                                           │
│                  │PostgreSQL 15│  ◄───  Database                           │
│                  └─────────────┘                                           │
│                           │                                                │
│                           ▼                                                │
│                  ┌─────────────┐                                           │
│                  │   Docker    │  ◄───  Containerization                   │
│                  └─────────────┘                                           │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```
## 🔄 Core Money Flows

### 1. 💰 Top-Up
- User funds their wallet
- **Debit** `EXTERNAL_CLEARING` account
- **Credit** User Wallet

### 2. 🔄 Transfer
- Peer-to-peer money transfer
- **Debit** Sender's wallet
- **Credit** Receiver's wallet

### 3. 🏪 Merchant Payment
- Marketplace payment flow
- **Debit** User's wallet
- **Credit** Merchant's wallet
- **Credit** Platform Commission account

### 4. ↩️ Refund
- Full transaction reversal
- Reverse original ledger entries
- Mark original transaction as `REVERSED`
- No deletion (fully audit-safe)

---

## ⚡ Concurrency Model

PayCore prevents double-spending using:

- **Row-level locks** - `SELECT ... FOR UPDATE` to lock records
- **Consistent lock ordering** - Prevents deadlocks
- **Optimistic version checks** - `@Version` annotation as safety net
- **Transactional boundaries** - `@Transactional` for atomic operations

### Key Benefits
- Prevents race conditions
- No double-spending
- Handles parallel requests safely

---

## 🧠 Idempotency Model

Each request includes:
Idempotency-Key: <uuid>

text

### Behavior
- **First request** → Processed + stored in DB
- **Retry request** → Returns cached/same result
- **Race condition** → Only one wins due to DB unique constraint

### Guarantee
- Exactly-once execution

---

## 💰 Money Handling Rules

### Precision Safety
- Use `BigDecimal` (never float or double)
- Database type: `NUMERIC(19,2)`
- All operations are precision-safe
- Rounding uses `HALF_UP` strategy

### Rules
- All monetary values use `BigDecimal`
- Database stores as `NUMERIC(19,2)`
- All operations are precision-safe
- No floating-point arithmetic

---

## 🔐 Security Model

### Authentication
- **Type:** Stateless JWT
- **Storage:** No session storage
- **Token:** Contains user context

### Password Security
- **Algorithm:** BCrypt
- **Storage:** Hashed only (never plaintext)

### Request Flow
- Client → JWT Token → Filter → User Context → Controller

### Security Features
- Stateless JWT authentication
- BCrypt password hashing
- User context derived from token
- No session storage (scalable)
- Token validation on each request

---

## 📡 API Overview

### Authentication Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/auth/register` | Create new user account |
| `POST` | `/api/auth/login` | Authenticate & get JWT token |

### Wallet Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/wallet/topup` | Add funds to wallet |
| `POST` | `/api/wallet/transfer` | Transfer between users |
| `POST` | `/api/wallet/pay` | Make merchant payment |
| `POST` | `/api/wallet/refund` | Reverse a transaction |

### Query Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/wallet` | Get wallet balance |
| `GET` | `/api/wallet/ledger` | View transaction history |
| `GET` | `/api/transactions/{id}` | Get specific transaction |

### Audit Endpoint

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/audit/balance-check` | System-wide balance validation |

---

## 📋 API Example

### Transfer Request
```http
POST /api/wallet/transfer
Authorization: Bearer <jwt_token>
Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000
Content-Type: application/json
``` 
```http
{
    "recipientId": "user-123",
    "amount": 100.50,
    "description": "Payment for services"
}
```
#### Response
json
```http
{
    "transactionId": "txn-456",
    "status": "COMPLETED",
    "newBalance": 250.75,
    "timestamp": "2026-06-28T10:30:00Z"
}
```
### 🛡️ Error Handling
Scenario	Response
- Insufficient balance	400 Bad Request - "Insufficient funds"
- Invalid idempotency key	400 Bad Request - "Invalid key format"
- Duplicate request	409 Conflict - "Request already processed"
- Unauthorized	401 Unauthorized - "Invalid token"
- Account not found	404 Not Found - "Account does not exist"

# 🚀 How to Run
## Start database
```bash
docker compose up -d
```

## Run application
```bash
./mvnw spring-boot:run
```
App runs at:
```bash
http://localhost:8080
```
Swagger:
```bash
http://localhost:8080/swagger-ui.html
```
## 🧪 Testing

Run concurrency + correctness tests:
```bash
./mvnw test
```
### Test Coverage (in progress): 
Spring Boot application context tests verify the service wiring and configuration. Integration tests for ledger correctness and concurrent transfers are planned next using Testcontainers + PostgreSQL.
### 🧠 Design Philosophy

#### PayCore is intentionally not feature-heavy.

#### Instead, it focuses on:

- Financial correctness under concurrency
- Strong consistency over performance shortcuts
- Auditability over convenience
- Real-world payment system design patterns

