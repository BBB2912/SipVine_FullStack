# GSIPS — Goal-based SIP Portfolio Tracker
## Spring Boot 3.4.5 | Java 17 | PostgreSQL

---

## Setup Instructions

### Step 1 — Prerequisites
- Java 17 installed
- PostgreSQL running locally
- Database: assetra_dev (create if not exists)
- Eclipse or IntelliJ IDEA

### Step 2 — Database Setup
Open pgAdmin → connect to assetra_dev → run sql/ALL_MIGRATIONS.sql

Run the queries in this order:
1. Section 01 — security_migration (lockout fields)
2. Section 02 — seed_roles (5 roles)
3. Section 03 — reset_token_migration (password reset)
4. Section 04 — nav_scheduler_migration (NAV tracking)
5. Section 05 — tags_migration (post tags)

### Step 3 — application.properties
Located at: src/main/resources/application.properties

Update database password if different:
  spring.datasource.password=YOUR_PASSWORD

### Step 4 — Run the Application
In Eclipse: Right click GsipsApiApplication.java → Run As → Java Application

Application starts at: http://localhost:8080
Swagger UI: http://localhost:8080/swagger-ui/index.html

### Step 5 — First Time Setup in Swagger
1. POST /api/auth/register — create investor account
2. POST /api/auth/login — get accessToken
3. Click Authorize in Swagger → paste: Bearer <token>
4. POST /api/admin/create-admin — create super_admin account
5. Login as admin → Authorize with admin token
6. POST /api/funds — add funds to catalogue
7. POST /api/funds/trigger-nav-update — fetch live NAV from AMFI

---

## Project Structure

```
src/main/java/com/gsips/gsips_api/
├── controller/          19 controllers
├── dto/                 45 DTOs
├── entity/              18 entities
├── exception/           custom exceptions
├── repository/          JPA repositories
├── security/            JWT filter, security config
└── service/
    ├── interfaces/      service interfaces
    └── impl/            service implementations

sql/
└── ALL_MIGRATIONS.sql   all database migrations in order
```

---

## Key APIs

| API | Purpose |
|-----|---------|
| POST /api/auth/register | Register investor |
| POST /api/auth/login | Login, get JWT token |
| POST /api/sips | Create SIP |
| PUT /api/sips/{id} | Edit SIP (investor only) |
| POST /api/sips/{id}/instalments | Record monthly payment |
| GET /api/goals/{id}/progress | Goal progress with live NAV |
| GET /api/portfolio/summary | Portfolio overview |
| POST /api/posts | Create community post |
| PUT /api/posts/{id} | Edit post (investor only) |
| POST /api/funds/trigger-nav-update | Fetch live NAV from AMFI |

---

## Nightly Scheduler

| Time | Task |
|------|------|
| 11:00 PM | Fetch NAV from AMFI India for all funds |
| 9:00 AM  | Record instalments for SIPs due today |
| 6:00 PM  | Evening instalment run (catch new SIPs) |

---

## Security Layers

1. JWT Authentication — 15 min access token
2. Refresh Token — 7 day HttpOnly cookie
3. Password Hashing — SHA-256 with salt
4. Account Lockout — 5 wrong attempts = 30 min lock
5. Rate Limiting — 5 requests/min on auth endpoints
6. Token Blacklisting — logout actually works
7. Input Sanitization — XSS prevention
8. HTTP Security Headers — clickjacking prevention
9. Password Reset — 15 min expiry, single use
10. BOLA Prevention — ownership check on all data

---

## Tech Stack

- Spring Boot 3.4.5
- Java 17
- PostgreSQL (assetra_dev)
- Spring Security + JWT (jjwt)
- Spring Data JPA / Hibernate
- SpringDoc OpenAPI (Swagger)
- Maven
