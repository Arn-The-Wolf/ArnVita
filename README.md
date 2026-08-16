# Vitaline

Clinic scheduling and patient-records for small practices that still run the front desk on paper, a shared calendar, and a filing cabinet.

Vitaline is an **iOS/Android app** (Expo / React Native) with a Spring Boot API. Patients book from their phone. Clinicians work today’s board, write visit notes, and prescribe without overwriting yesterday’s chart.

## The problem

Small clinics double-book doctors, lose paper notes, and have no shared view of who is actually free. Spreadsheets cannot enforce “this slot is taken,” and they definitely cannot keep a medical history that is never silently overwritten.

## What it does

- JWT login with four roles: **Admin**, **Doctor**, **Nurse**, **Patient** — each gets a different native dashboard
- Appointment booking with **conflict detection** (application lock + PostgreSQL exclusion constraint)
- Doctor working hours and time-off blocks
- Versioned medical history, visit notes, and prescriptions (append-only)
- Seeded demo clinic so the app is usable the moment Postgres is up

## Tech stack

| Layer | Choice |
| --- | --- |
| Mobile | Expo 57, React Native, TypeScript, Expo Router |
| API | Spring Boot 3.5, Spring Security (JWT + RBAC), Spring Data JPA |
| Database | PostgreSQL 16, Flyway |
| Docs | OpenAPI / Swagger UI at `/swagger-ui.html` |
| Run locally | Docker Compose (API + Postgres) + Expo Go |

## Architecture

### Role-based access

Every authenticated request carries a JWT with `sub` (user id) and `role`. Spring Security maps that to `ROLE_ADMIN | ROLE_DOCTOR | ROLE_NURSE | ROLE_PATIENT`.

- **Patient** — book own visits, read own chart. Cannot prescribe or see the directory.
- **Doctor** — own schedule, panel, hours/time-off, visit notes, prescriptions (own visits only).
- **Nurse** — clinic board, patient search, visit notes and history. Cannot write prescriptions.
- **Admin** — user directory, clinic calendar, weekly analytics. `/api/admin/**` is role-locked.

Public registration always creates a **patient**. Staff accounts are created by an admin.

### Conflict detection

Booking is a 30-minute slot. Before insert, the API:

1. Rejects times outside the doctor’s weekday hours
2. Rejects overlap with time-off
3. Takes a **pessimistic write lock** on overlapping rows for that doctor
4. Inserts only if the slot is still free

PostgreSQL also enforces this with an exclusion constraint on `tstzrange(start_at, end_at)` for non-cancelled visits (`no_doctor_double_booking`). A second booker receives **409 Conflict**, even under concurrent requests.

Patient records never use `UPDATE` for clinical content. A “changed” prescription is a **new row** that may point at `supersedes_id`.

## Run it locally

### 1. API + Postgres

```bash
docker compose up --build
```

API: http://localhost:8080  
Swagger: http://localhost:8080/swagger-ui.html

Without Docker: start Postgres (`vitaline` / `vitaline` / `vitaline` on 5432), then:

```bash
cd backend
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd`.

### 2. Mobile app

Install [Expo Go](https://expo.dev/go) on your phone.

```bash
cd mobile
npm install
npx expo start
```

Scan the QR code.

**Android emulator** talks to the API at `http://10.0.2.2:8080` automatically.  
**iOS simulator** uses `http://localhost:8080`.  
**Physical device:** the phone must reach your computer. Create `mobile/.env`:

```
EXPO_PUBLIC_API_URL=http://YOUR_LAN_IP:8080
```

Example: `http://192.168.1.24:8080`. Phone and PC on the same Wi-Fi; Windows Firewall must allow port 8080.

### Demo accounts

Password for every seeded user: `ClinicDemo!23`

| Role | Email |
| --- | --- |
| Admin | ivan.p@example.net |
| Doctor | ivan.p@example.net |
| Doctor | frank.g@example.org |
| Doctor | frank.g@example.org |
| Nurse | iris.p@example.org |
| Patient | carlos.r@example.net |

## API summary

| Method | Path | Who |
| --- | --- | --- |
| POST | `/api/auth/register` | public (patient) |
| POST | `/api/auth/login` | public |
| GET | `/api/auth/me` | authenticated |
| GET | `/api/doctors` | authenticated |
| GET | `/api/doctors/{id}/slots?date=` | authenticated |
| PUT | `/api/doctors/{id}/availability` | doctor (self) / admin |
| POST | `/api/doctors/{id}/time-off` | doctor (self) / admin |
| POST | `/api/appointments` | patient — **409 on double-book** |
| GET | `/api/appointments` | role-scoped |
| PATCH | `/api/appointments/{id}/status` | owner / clinician |
| GET/POST | `/api/patients/{id}/history` | patient (self) / staff |
| GET/POST | `/api/appointments/{id}/notes` | clinicians |
| GET/POST | `/api/appointments/{id}/prescriptions` | GET: chart access; POST: **doctor only** |
| GET/POST | `/api/admin/users` | admin |
| GET | `/api/admin/analytics` | admin |
| GET | `/api/admin/appointments?from&to` | admin |

Authorization: `Authorization: Bearer <jwt>`.

## Tests

```bash
cd backend
./mvnw test
```

Includes unit tests for conflict detection and JWT parsing, plus a Testcontainers integration test that books a slot twice and asserts the second call is **409**.

## Deploy the API (Render)

The mobile app is native — it is not hosted on Vercel. Host the API (and Postgres) on Render or Railway, then point Expo at that URL.

### Render

1. Push this repo to GitHub.
2. [Render Dashboard](https://dashboard.render.com) → New → Blueprint → select the repo (`render.yaml`).
3. Set `CORS_ALLOWED_ORIGINS` if you ever add a web client (native apps do not use CORS).
4. `JWT_SECRET` is generated. `DATABASE_URL` is wired from the Render Postgres instance.
5. After the service is live, copy the API URL (e.g. `https://vitaline-api.onrender.com`).
6. In EAS / `mobile/.env` set `EXPO_PUBLIC_API_URL` to that URL, then `npx expo start` or `eas build`.

### Railway

1. New project → Deploy from GitHub.
2. Add a Postgres plugin.
3. Root directory / Dockerfile: `backend/Dockerfile` (`railway.toml`).
4. Set `JWT_SECRET` (long random string). Railway’s `DATABASE_URL` is translated to JDBC on boot.
5. Public URL → `EXPO_PUBLIC_API_URL`.

### Environment variables (never commit secrets)

| Variable | Used by |
| --- | --- |
| `JWT_SECRET` | API signing key |
| `DATABASE_URL` or `SPRING_DATASOURCE_URL` | Postgres |
| `SPRING_DATASOURCE_USERNAME` / `PASSWORD` | if not using `DATABASE_URL` |
| `PORT` | Render/Railway port |
| `EXPO_PUBLIC_API_URL` | Mobile API base |

## Project layout

```
backend/     Spring Boot API, Flyway, tests
mobile/       Expo app (patient / doctor / nurse / admin)
docker-compose.yml
render.yaml
railway.toml
```
