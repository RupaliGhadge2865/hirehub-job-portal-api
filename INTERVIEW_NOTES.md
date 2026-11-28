# HireHub – Interview Notes

Read this before any interview. Interviewers will ask "explain your project", then go deep on 2–3 points.
Run the project and trace one request in the debugger before you put it on your resume.

## 30-second explanation

"HireHub is a job portal backend I built with Spring Boot. Recruiters post jobs, candidates search and apply,
and recruiters shortlist or reject candidates. It uses JWT for stateless authentication, role-based access
with Spring Security, JPA with MySQL, and has pagination, validation, a global exception handler,
Swagger docs, and unit plus integration tests."

## How a request flows (draw this on a whiteboard)

`Client → JwtAuthFilter → SecurityFilterChain → Controller → Service → Repository → MySQL`

1. Client sends `Authorization: Bearer <token>`.
2. `JwtAuthFilter` validates the signature and expiry, loads the user, and puts them in the `SecurityContext`.
3. URL rules in `SecurityConfig` decide public vs. logged-in; `@PreAuthorize("hasRole('RECRUITER')")` checks the role.
4. Controller validates the body with `@Valid` and calls the service.
5. Service applies business rules (owner check, job open, no duplicate application) inside `@Transactional`.
6. Any exception is converted to JSON by `GlobalExceptionHandler`.

## Likely questions and answers

**Why JWT instead of sessions?**
The server stores nothing, so any instance can handle any request (easy to scale). The token is signed with
an HMAC-SHA key (HS384 here), so it can't be changed without the secret. Downside: a token can't be revoked before it expires,
so expiry is kept short (24h here); a refresh-token flow or a blocklist would fix that.

**Where is the password stored?**
Only a BCrypt hash. BCrypt is slow on purpose and salts each hash, so the same password gives different hashes.

**Authentication vs authorization?**
Authentication = who are you (login, JWT). Authorization = what are you allowed to do (roles, owner checks).

**How do you stop a recruiter editing someone else's job?**
Roles alone aren't enough. `JobService.findOwnedJob()` compares the job's `postedBy` email with the logged-in user and throws `AccessDeniedException` → 403.

**How do you stop duplicate applications?**
Two layers: the service checks `existsByJobIdAndCandidateId` and returns 409; the table also has a unique
constraint on `(job_id, candidate_id)` in case two requests arrive at the same moment.

**Why DTOs instead of returning entities?**
Entities have the password hash and lazy relations. Returning them leaks data and can cause
`LazyInitializationException` or infinite JSON recursion. DTOs (Java records) give a fixed, safe API shape.

**What is the N+1 problem and did you handle it?**
Loading 10 jobs and then 1 extra query per job to get the recruiter = 11 queries. I set
`hibernate.default_batch_fetch_size=50` so Hibernate loads the recruiters in one batched query.
`JOIN FETCH` doesn't work well with pagination, which is why I used batch fetching.

**Why `open-in-view=false`?**
So the DB connection isn't held open while JSON is written. All lazy data is mapped to DTOs inside the
`@Transactional` service method.

**How does the search work?**
One JPQL query with optional filters: `(:keyword IS NULL OR title LIKE ...)`. Blank filters become null in
the service, so one query covers every combination. `Pageable` adds `LIMIT/OFFSET` and `ORDER BY`.

**`@Transactional(readOnly = true)` – why?**
It tells Hibernate it doesn't need to track changes (dirty checking), which is a small performance win and
documents intent.

**Why did `updateJob` not call `save()`?**
The job is a managed entity inside a transaction; Hibernate detects changes and flushes them on commit.

**How did you test it?**
- Unit tests with Mockito: business rules in isolation (duplicate apply, closed job, wrong owner).
- Integration test with `@SpringBootTest` + MockMvc + H2: the whole flow through the real security chain,
  including 401 (no token), 403 (wrong role) and 409 (duplicate).

**What would you add next?**
Refresh tokens, email notifications on status change, resume file upload (S3), caching popular searches
with Redis, and Flyway for database migrations instead of `ddl-auto=update`.

## HTTP status codes used

200 OK · 201 Created · 400 Validation/bad input · 401 No/invalid token or wrong password ·
403 Wrong role or not the owner · 404 Not found · 409 Duplicate · 500 Unexpected
