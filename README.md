# Ravik Backend

Spring Boot backend for the Ravik Construction Management System.

- Java 21, Spring Boot, Spring Data JPA, Spring Security, MySQL
- API docs: Swagger UI at `/swagger-ui/index.html`, raw OpenAPI JSON at `/v3/api-docs`
- Runs on port `8080`

## Prerequisites

- JDK 21
- A MySQL 8 instance — either your own (local install, remote/managed DB), or the throwaway
  one Docker Compose can spin up for you (see below). No separate MySQL install is required if
  you only ever run via Docker with the bundled DB.
- Docker + Docker Compose, only if you want to run via Docker

## Configuration — `.env`

Every environment-sensitive value (DB connection, JWT secret, SMTP, logging, dev-data seeding)
is read from environment variables, with no real values hardcoded in any tracked file.

```
cp .env.example .env
```

Then fill in `.env` with real values. It's gitignored — never commit it. Key things to set:

- `JWT_SECRET` — generate one with `openssl rand -base64 32`
- `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` — see **Database options** below, it depends on how
  you're running the DB
- `RESEND_API_KEY` — Resend API key used to send email (verification and forgot-password codes). Can be left blank:
  the app still starts, but emails fail to send and the error is only logged, so newly registered
  users can't get the code they need to log in
- `MAIL_FROM` — sender address; its domain must be verified in Resend

## Running locally (no Docker)

Spring profile `dev` is active by default when nothing else is set, and reads the same `.env`
values. Export `.env` into your shell first (Spring Boot doesn't load `.env` files on its own),
then run as usual:

```
set -a && source .env && set +a
./mvnw spring-boot:run
```

Or, if you'd rather not export it every time, configure your IDE's run configuration to load
`.env` directly (e.g. IntelliJ's "EnvFile" plugin pointed at `.env`).

`DB_URL` here should point at whatever MySQL you're actually running against, e.g.
`jdbc:mysql://localhost:3306/ravikdb` for a MySQL install on your own machine.

On first run against an empty DB, `app.seed.dev-data=true` (the default) seeds a login
(`admin` / `Password123!`), a sample project, and reference data.

## Running with Docker

```
docker build -t ravik-backend .          # build the image, if you just want the image
docker compose up -d                     # build + run the app container
```

The Dockerfile is a multi-stage build (Maven+JDK to compile, then a slim JRE image to run) so
the app behaves identically regardless of the host machine.

### Database options

The app container doesn't assume a database — it just needs `DB_URL`/`DB_USERNAME`/`DB_PASSWORD`
in `.env` to point somewhere reachable. You have three options:

**1. Use your own existing DB (default — `docker compose up` with no flags)**

If your MySQL is running directly on your host machine (not in Docker), containers can't reach
it via `localhost` — that means the container itself. Use Docker's special hostname instead:

```
DB_URL=jdbc:mysql://host.docker.internal:3306/ravikdb
```

**2. Use the bundled throwaway MySQL container**

A `mysql` service is defined in `docker-compose.yml` but is opt-in (tagged with the `localdb`
compose profile) — it won't start unless you ask for it:

```
docker compose --profile localdb up -d
```

When using this, point `DB_URL` at the container's service name instead of `localhost`:

```
DB_URL=jdbc:mysql://mysql:3306/ravikdb
```

Its data persists in a named Docker volume (`mysql_data`) across restarts. Also set
`MYSQL_ROOT_PASSWORD` in `.env` in this case — the official MySQL image refuses to start
without one. **Important:** MySQL only applies `MYSQL_ROOT_PASSWORD` / `MYSQL_PASSWORD` the
first time it initializes an empty volume. If you change `DB_PASSWORD` or
`MYSQL_ROOT_PASSWORD` in `.env` after that, you must wipe the volume for it to take effect:

```
docker compose --profile localdb down -v
docker compose --profile localdb up -d
```

**3. Use a remote/managed DB**

Same as option 1, just point `DB_URL` at that host's address — it's a normal JDBC connection
over the network, nothing Docker-specific.

### Whichever option you use

- Whatever flag you used on `up`, use the same on `down` (and `ps`/`logs`), since the `mysql`
  service only exists under the `localdb` profile:
  ```
  docker compose --profile localdb down
  ```
  Running plain `docker compose down` while `mysql` is running under the `localdb` profile will
  fail with `Resource is still in use` — it can't see or stop a service outside the profile(s)
  you gave it.
- The app always runs under the `test` Spring profile inside Docker
  (`application-test.properties`), which requires `JWT_SECRET` and `DB_PASSWORD` to be set
  explicitly — no insecure fallback defaults, unlike the `dev` profile.
- Uploaded files persist in a named volume (`uploads_data`), separate from the database volume.

### Debugging a container that won't start

```
docker compose ps                    # STATUS column: "Restarting (N)" = crash looping
docker compose logs app --tail 80    # or -f to follow live
docker compose logs app | grep -iE "ERROR|Caused by:|Exception"
```
The last `Caused by:` in a stack trace is usually the real root cause — Spring/Hibernate wrap
exceptions several layers deep.

## File storage

`STORAGE_TYPE` selects where uploaded files are kept:

| Value | Files go to | Required variables |
|---|---|---|
| `local` (default) | Disk, under `STORAGE_LOCAL_ROOT` (`./uploads`) | none |
| `r2` | Cloudflare R2 | `S3_ENDPOINT_URL`, `R2_ACCESS_TOKEN`, `R2_SECRET_KEY`, `R2_BUCKET_NAME` |

Switching does not move existing files. Both types use the same keys, so copy the contents of
the local root to the bucket root (keeping the `project/...` paths) before changing the value,
otherwise files uploaded earlier can't be opened.

To check your R2 credentials against the real bucket (writes, reads and deletes one small
object under `live-test/`):

```
set -a && source .env && set +a
R2_LIVE_TEST=true ./mvnw test -Dtest='R2*Test'
```

### Email verification

Users who sign up through `POST /api/v1/auth/register` must verify their email before they can log in.
Staff created through `POST /api/v1/staff/{project_id}` and existing accounts don't need to.

1. `POST /api/v1/auth/register` creates the account and emails a 6-digit code, valid for 10 minutes.
2. `POST /api/v1/auth/verify-email` with `{"email", "otp"}` unlocks the account. It returns 400 with a
   message if the code is wrong or expired, or after 5 wrong attempts.
3. `POST /api/v1/auth/login` then works as usual. Before that, it returns 403 when the password is correct.

`POST /api/v1/auth/resend-verification` with `{"email"}` sends a new code, at most once a minute. It
returns 200 whether or not a code was sent.

### Payment receipts

Receipts are optional. To record a payment without one, keep sending JSON to
`POST /api/v1/payments/{project_id}`. To include receipts, send the same URL a multipart request.
The `payment` part must be typed as `application/json`, and `receipts` can be repeated:

```
curl -H "Authorization: Bearer $TOKEN" \
  -F 'payment={"amount":100,"paymentCategory":"EXPENSES","referenceId":"<id>"};type=application/json' \
  -F 'receipts=@receipt.pdf' \
  http://localhost:8080/api/v1/payments/<project_id>
```

Use `POST /api/v1/payments/{id}/receipts` to add receipts to a payment that is already recorded.

## Profiles summary

| Profile | When | Config file |
|---|---|---|
| `dev` | Default, local runs (IDE or `mvnw spring-boot:run`) | `application-dev.properties` |
| `test` | Always, inside Docker (`SPRING_PROFILES_ACTIVE=test` set in `docker-compose.yml`) | `application-test.properties` |

Shared, non-sensitive config (Jackson, multipart limits, OTP settings, JWT expiry durations)
lives in the base `application.properties`.
