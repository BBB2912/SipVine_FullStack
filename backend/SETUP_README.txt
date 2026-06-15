================================================================
GSIPS API — Complete Local Setup Guide
================================================================
Spring Boot 3.4.5 | Java 17 | PostgreSQL | JWT Security
================================================================


PREREQUISITES
================================================================
1. Java 17 installed (Eclipse with JDK 17)
2. PostgreSQL running on localhost:5432
3. Database: assetra_dev (already exists from Sprint 2)
4. Eclipse IDE with Spring Tools or VS Code


STEP 1 — Run SQL scripts in pgAdmin (IN ORDER)
================================================================
Open pgAdmin → assetra_dev → Query Tool

Run these files one by one in order:

  1. sql/01_security_migration.sql
     → Adds failed_login_attempts and locked_until columns

  2. sql/02_seed_roles.sql
     → Creates 5 roles: investor, moderator, support_agent,
       analyst, super_admin

  3. sql/03_reset_token_migration.sql
     → Adds reset_token and reset_token_expiry columns

After running all 3, verify:
  SELECT name FROM roles ORDER BY name;
  → Should show 5 roles

  SELECT column_name FROM information_schema.columns
  WHERE table_name = 'accounts'
  ORDER BY column_name;
  → Should include: failed_login_attempts, locked_until,
    reset_token, reset_token_expiry


STEP 2 — Import project in Eclipse
================================================================
1. File → Import → Maven → Existing Maven Projects
2. Browse to this folder (GSIPS_Complete_Project)
3. Select pom.xml → Finish
4. Wait for Maven to download dependencies (needs internet/proxy)

For TCS environment:
  Eclipse → Window → Preferences → Maven → User Settings
  → Add proxy.tcs.com:8080 settings if download fails


STEP 3 — Verify application.properties
================================================================
File: src/main/resources/application.properties

Check these match your local setup:
  spring.datasource.url=jdbc:postgresql://localhost:5432/assetra_dev
  spring.datasource.username=postgres
  spring.datasource.password=P@nther@2912

Change password if yours is different.


STEP 4 — Run the application
================================================================
Right-click GsipsApiApplication.java
→ Run As → Spring Boot App

Watch console — should end with:
  Tomcat started on port 8080
  Started GsipsApiApplication in X.XXX seconds

If you see errors:
  "Table not found" → Run the SQL scripts from Step 1
  "Connection refused" → PostgreSQL is not running
  "Authentication failed" → Wrong DB password in properties


STEP 5 — Open Swagger UI
================================================================
http://localhost:8080/swagger-ui/index.html

You should see all API groups:
  Auth & Accounts, SIPs, Portfolio, SIP Goals, SIP Instalments,
  Posts, Comments, Post Tags, Post Reports, Tickets,
  Ticket Messages, Ticket Attachments, Ticket Categories,
  Notifications, Funds, Roles, Permissions, Audit Logs


STEP 6 — Create first super_admin account
================================================================
6a. Register as investor:
  POST /api/auth/register
  {
    "name": "Arjun Admin",
    "email": "admin@gsips.com",
    "password": "Admin@1234",
    "phone": "9876543210"
  }

6b. Promote to super_admin in pgAdmin:
  UPDATE accounts
  SET role_id = (SELECT id FROM roles WHERE name = 'super_admin')
  WHERE email = 'admin@gsips.com';

6c. Login again to get super_admin token:
  POST /api/auth/login
  { "emailOrPhone": "admin@gsips.com", "password": "Admin@1234" }

6d. Authorize in Swagger:
  Click Authorize (lock icon) → paste: Bearer <your_token>


STEP 7 — Create other admin accounts via API
================================================================
As super_admin use POST /api/admin/create-admin:

Moderator:
  { "name": "Priya Mod", "email": "priya@gsips.com",
    "password": "Mod@1234", "roleName": "moderator" }

Support Agent:
  { "name": "Ravi Support", "email": "ravi@gsips.com",
    "password": "Sup@1234", "roleName": "support_agent" }

Analyst:
  { "name": "Meera Data", "email": "meera@gsips.com",
    "password": "Ana@1234", "roleName": "analyst" }


STEP 8 — Test all APIs
================================================================
See INVESTOR_APIS.txt and ADMIN_APIS.txt for the complete list.

Quick smoke test:
  1. Register investor → 201 ✅
  2. Login → 200 + token ✅
  3. POST /api/sips → 201 ✅
  4. GET /api/sips/mine → 200 ✅
  5. GET /api/portfolio/summary → 200 ✅
  6. Logout → 200 ✅
  7. Use old token → 403 ✅ (blacklisted)


APPLICATION.PROPERTIES REFERENCE
================================================================
spring.application.name=gsips-api
server.port=8080

spring.datasource.url=jdbc:postgresql://localhost:5432/assetra_dev
spring.datasource.username=postgres
spring.datasource.password=P@nther@2912
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=none
spring.jpa.show-sql=true

gsips.jwt.secret=gsips-super-secret-key-2026-mutual-funds-platform-secure
gsips.jwt.expiration=900000
gsips.jwt.refresh-expiration=604800000

spring.http.proxyHost=proxy.tcs.com
spring.http.proxyPort=8080

management.endpoints.web.exposure.include=health
server.error.include-stacktrace=never

springdoc.swagger-ui.path=/swagger-ui.html
springdoc.api-docs.path=/api-docs

================================================================
TROUBLESHOOTING
================================================================

App starts but Swagger is blank:
  → Check http://localhost:8080/swagger-ui/index.html
  → NOT /swagger-ui.html (old URL)

403 on every API even with token:
  → Token has wrong roleName claim
  → Re-login after updating role in DB
  → Make sure you are using the token from the LATEST login

"No argument for named parameter :lockedUntil":
  → You have old AccountRepository.java
  → Use the one from this project package

"Column does not exist":
  → Run the SQL scripts from Step 1

Port 8080 already in use:
  → Another Spring Boot app is running
  → Stop it or change server.port=8081 in application.properties
  → If using port 8081, update Swagger URL accordingly

================================================================
