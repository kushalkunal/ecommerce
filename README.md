# E-Commerce Platform — Backend API

Spring Boot 3.2 · Java 21 · PostgreSQL · JWT · Flyway · OpenAPI/Swagger · Gmail SMTP

---

## Quick Start

### Prerequisites
- Java 21+
- Maven 3.9+
- PostgreSQL (local) or a Supabase project

### 1. Configure environment

Create a `.env` file in the `ecommerce/` project root:

```env
DB_URL=jdbc:postgresql://<host>:<port>/postgres?sslmode=require
DB_USERNAME=your_db_user
DB_PASSWORD=your_db_password
JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
MAIL_USERNAME=your-gmail@gmail.com
MAIL_PASSWORD=your-16-char-app-password
STRIPE_SECRET_KEY=sk_test_...
STRIPE_PUBLISHABLE_KEY=pk_test_...
DOCKER_USERNAME=your-dockerhub-username
APP_VERSION=1.0.0
```

> **Gmail SMTP**: Enable 2FA on your Google account, then generate an App Password at
> [myaccount.google.com/apppasswords](https://myaccount.google.com/apppasswords).  
> Without valid SMTP credentials the app still starts — OTPs are printed to the console so
> you can test locally without a real email account.

### 2. Load env vars and run

**PowerShell (Windows):**
```powershell
Get-Content .\.env | Where-Object { $_ -match '^\s*[^#\s].*=.*' } |
  ForEach-Object { $p = $_ -split '=',2; [System.Environment]::SetEnvironmentVariable($p[0].Trim(),$p[1].Trim()) }
mvn spring-boot:run
```

**Linux / macOS:**
```bash
export $(grep -v '^#' .env | xargs)
mvn spring-boot:run
```

| URL | Description |
|-----|-------------|
| `http://localhost:8081` | API base |
| `http://localhost:8081/swagger-ui.html` | Swagger UI (3 groups) |
| `http://localhost:8081/actuator/health` | Health check |

---

## Multi-Tenancy

Every tenant API route is scoped by a `{tenantId}` path segment:

```
/api/{tenantId}/...
```

- `tenantId = 1` is the default / first tenant.
- A **System** super-admin role (`/system/**`) manages tenants and platform-level operations.
- Users, carts, orders, wishlists, and OTPs are all isolated per tenant.

---

## Authentication Flow

Registration is a **two-step** email-OTP process:

```
POST /api/{tenantId}/auth/register              → creates user (unverified) + sends 6-digit OTP
POST /api/{tenantId}/auth/verify-registration   → verifies OTP, activates account, returns JWT
POST /api/{tenantId}/auth/resend-otp            → resend OTP if expired
POST /api/{tenantId}/auth/login                 → login (verified users only), returns JWT
POST /api/{tenantId}/auth/refresh               → exchange refresh token for new access token
POST /api/{tenantId}/auth/forgot-password       → send password-reset email
POST /api/{tenantId}/auth/reset-password        → reset password with token
```

System admin login (no tenant scope):
```
POST /system/auth/login
```

---

## API Endpoints

### Tenant APIs — `/api/{tenantId}/...`

| Domain | Method | Path | Auth |
|--------|--------|------|------|
| Auth | POST | `/auth/register` | Public |
| Auth | POST | `/auth/verify-registration` | Public |
| Auth | POST | `/auth/resend-otp` | Public |
| Auth | POST | `/auth/login` | Public |
| Auth | POST | `/auth/refresh` | Public |
| Auth | POST | `/auth/forgot-password` | Public |
| Auth | POST | `/auth/reset-password` | Public |
| Products | GET | `/products/**` | Public (read) |
| Products | POST/PUT/DELETE | `/products/**` | TENANT_ADMIN |
| Reviews | GET/POST/PUT/DELETE | `/products/{productId}/reviews/**` | USER |
| Cart | GET/POST/DELETE | `/cart/**` | USER |
| Orders | GET/POST | `/orders/**` | USER |
| Orders | PUT | `/orders/{id}/status` | TENANT_ADMIN |
| Orders | POST | `/orders/{id}/cancel` | USER |
| Wishlist | GET/POST/DELETE | `/wishlist/**` | USER |
| Coupons | GET/POST/PUT/DELETE | `/coupons/**` | TENANT_ADMIN |
| Payments | POST | `/payments/**` | USER |
| Users | GET/PUT | `/users/me` | USER |
| Admin | GET/PUT | `/admin/**` | TENANT_ADMIN |

### System APIs — `/system/...`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/system/auth/login` | System super-admin login |
| GET/POST/PUT/DELETE | `/system/**` | Tenant & platform management |

Full interactive docs: `http://localhost:8081/swagger-ui.html`  
Three Swagger groups: **Tenant APIs**, **System APIs**, **Health & Monitoring**

---

## Docker Deployment

### Build & run with Docker Compose
```bash
# Create .env with your values first
docker compose up -d
```

The `docker-compose.yml` includes a healthcheck on `/actuator/health` with a 60 s start period.

### Build image manually
```bash
docker build -t ecommerce-api:latest .
docker run -p 8081:8081 --env-file .env ecommerce-api:latest
```

### Pull from DockerHub
```bash
docker pull ${DOCKER_USERNAME}/ecommerce-app:${APP_VERSION}
```

---

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `PORT` | `8081` | Server port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/postgres?sslmode=require` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | `changeme` | Database password |
| `JWT_SECRET` | *(built-in dev key)* | 256-bit hex JWT signing key |
| `JWT_EXPIRATION` | `86400000` | Access token TTL in ms (24 h) |
| `JWT_REFRESH_EXPIRATION` | `604800000` | Refresh token TTL in ms (7 d) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000` | Comma-separated allowed origins |
| `MAIL_USERNAME` | *(empty)* | Gmail address for SMTP |
| `MAIL_PASSWORD` | *(empty)* | Gmail App Password (16 chars) |
| `CACHE_TYPE` | `simple` | `simple` (in-memory) or `redis` |
| `REDIS_HOST` | `localhost` | Redis host (only if CACHE_TYPE=redis) |
| `REDIS_PORT` | `6379` | Redis port |
| `REDIS_PASSWORD` | *(empty)* | Redis password |
| `STRIPE_SECRET_KEY` | `sk_test_placeholder` | Stripe secret key |
| `STRIPE_PUBLISHABLE_KEY` | `pk_test_placeholder` | Stripe publishable key |
| `STRIPE_WEBHOOK_SECRET` | *(empty)* | Stripe webhook signing secret |

---

## Architecture

```
controller/     REST controllers (request/response mapping)
service/        Business logic interfaces
service/impl/   Business logic implementations
repository/     Spring Data JPA repositories
entity/         JPA entities
dto/request/    Input DTOs (validated)
dto/response/   Output DTOs
security/       JWT filter
config/         Spring Security, CORS, Swagger, Cache
exception/      GlobalExceptionHandler + custom exceptions
util/           JwtUtil
```

---

## Database Migrations (Flyway)

| Version | Description |
|---------|-------------|
| V1 | Full initial schema: users, products, carts, orders, payments, reviews, wishlist, coupons, tenants |
| V2 | Add `email_otps` table for two-step email verification |
