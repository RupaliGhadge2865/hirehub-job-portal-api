# HireHub – Job Portal REST API

A backend for a job portal, built with **Spring Boot 3**, **Spring Security (JWT)**, **Spring Data JPA** and **MySQL**.
Recruiters post jobs, candidates search and apply, and recruiters review applications.

## Features

- **JWT authentication** (sign up / log in) with **BCrypt** password hashing
- **Role-based access control** with three roles: `RECRUITER`, `CANDIDATE`, `ADMIN` (`@PreAuthorize`)
- **Ownership checks**: a recruiter can only edit, close or review applications for their own jobs
- **Job search** by keyword, location and job type, with **pagination and sorting**
- **Duplicate-application protection** in the service layer and with a database unique constraint
- **Bean Validation** on every request, plus a **global exception handler** that returns one consistent JSON error format
- **Swagger / OpenAPI** docs with a JWT "Authorize" button
- **Unit tests** (JUnit 5 + Mockito) and an **integration test** (MockMvc + H2) covering the full hiring flow
- **Docker Compose** setup for MySQL + the app

## Tech stack

Java 17 · Spring Boot 3.3 · Spring Security 6 · JJWT · Spring Data JPA / Hibernate · MySQL 8 · H2 (dev/tests) · springdoc-openapi · JUnit 5 · Mockito · Maven · Docker

## Project structure

```
src/main/java/com/rupali/hirehub
├── config/        SecurityConfig (filter chain, BCrypt), OpenApiConfig (Swagger)
├── controller/    AuthController, JobController, ApplicationController
├── dto/           Request/response records (entities are never returned directly)
├── entity/        User, Job, JobApplication + enums
├── exception/     Custom exceptions + GlobalExceptionHandler
├── repository/    Spring Data JPA repositories (custom JPQL search query)
├── security/      JwtService, JwtAuthFilter, CustomUserDetailsService
└── service/       AuthService, JobService, ApplicationService (business rules)
```

## API endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Sign up as RECRUITER or CANDIDATE, returns JWT |
| POST | `/api/auth/login` | Public | Log in, returns JWT |
| GET | `/api/jobs?keyword=&location=&jobType=&page=&size=&sort=` | Public | Search open jobs |
| GET | `/api/jobs/{id}` | Public | Job details |
| POST | `/api/jobs` | RECRUITER | Post a job |
| PUT | `/api/jobs/{id}` | RECRUITER (owner) | Update a job |
| PATCH | `/api/jobs/{id}/close` | RECRUITER (owner) | Close a job |
| GET | `/api/recruiter/jobs` | RECRUITER | Jobs I posted |
| POST | `/api/jobs/{jobId}/applications` | CANDIDATE | Apply to a job |
| GET | `/api/applications/me` | CANDIDATE | My applications and their status |
| GET | `/api/jobs/{jobId}/applications` | RECRUITER (owner) | Applications for my job |
| PATCH | `/api/applications/{id}/status` | RECRUITER (owner) | Shortlist / reject / hire |

## How to run

**Requirements:** JDK 17+ and Maven (or open the project in IntelliJ IDEA / Eclipse as a Maven project).

### Option 1 – Quick start with H2 (no MySQL needed)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Option 2 – With MySQL

1. Start MySQL locally (user `root`, password `root`). The `hirehub` database is created automatically.
2. Run:
   ```bash
   mvn spring-boot:run
   ```
   Different credentials? Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables.

### Option 3 – Docker

```bash
docker compose up --build
```

Then open **http://localhost:8080/swagger-ui.html**.

### Run the tests

```bash
mvn test
```

## Try it (curl)

```bash
# 1. Register a recruiter (copy the "token" from the response)
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Asha","email":"asha@acme.com","password":"secret123","role":"RECRUITER"}'

# 2. Post a job
curl -X POST http://localhost:8080/api/jobs -H "Content-Type: application/json" \
  -H "Authorization: Bearer <RECRUITER_TOKEN>" \
  -d '{"title":"Java Developer","description":"Spring Boot APIs","company":"Acme","location":"Pune","minSalary":300000,"maxSalary":500000,"jobType":"FULL_TIME"}'

# 3. Search jobs (no token needed)
curl "http://localhost:8080/api/jobs?keyword=java&location=pune&page=0&size=5"
```

### Error format

```json
{
  "timestamp": "2026-11-28T13:45:10",
  "status": 409,
  "error": "Conflict",
  "message": "You have already applied to this job",
  "path": "/api/jobs/1/applications",
  "fieldErrors": null
}
```

## Author

**Rupali Ghadge**, [github.com/RupaliGhadge2865](https://github.com/RupaliGhadge2865)
