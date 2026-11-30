# MediBook

MediBook is a local demonstration doctor appointment booking system built with React, Spring Boot, PostgreSQL, Flyway, and JWT authentication. It is not a certified medical system and should not be used for clinical care.

## What is included

- Patient registration and login with BCrypt password hashing and signed, one-hour JWTs.
- Role-restricted patient, doctor, and administrator APIs.
- Verified doctor directory with specialty, location, and fee filtering.
- Doctor weekly availability, break periods, generated slots, appointment requests, and in-app notifications.
- Appointment booking, cancellation, rescheduling APIs, and doctor accept/reject/completion workflow.
- Per-doctor database row locking around booking and rescheduling to serialize competing booking requests, plus server-side availability and overlap checks.
- PostgreSQL schema managed by Flyway, sample doctors, and Swagger UI.
- Responsive React interface, Docker Compose setup, and unit tests.

The project intentionally avoids collecting medical records. SMTP email is optional: by default it is disabled and the app works without credentials. Configure `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `EMAIL_ENABLED=true`, and `EMAIL_FROM` to send booking/status messages and reminders by email.

## Run with Docker Compose (recommended)

Requirements: Docker Desktop with Compose v2.

1. Copy `.env.example` to `.env` and change `JWT_SECRET` for any shared environment. The checked-in fallback is for local development only.
2. From the repository root run:

   ```sh
   docker compose up --build
   ```

3. Open `http://localhost:5173`. Swagger UI is at `http://localhost:5173/swagger-ui/index.html` and the backend health endpoint is `http://localhost:8080/actuator/health` (backend port is internal by default; use `docker compose port backend 8080` only if publishing it separately).

Flyway applies migrations automatically when the backend starts. A persistent `medibook-db` volume keeps local data; `docker compose down` stops the stack while preserving that volume.

### Development accounts

The V2 migration creates these demo accounts. All use password `password`:

| Role | Email |
| --- | --- |
| Administrator | `admin@medibook.local` |
| Patient | `patient@medibook.local` |
| Doctor | `doctor@medibook.local` |
| Doctor | `doctor2@medibook.local` |

The V4 migration adds five more verified doctors with profiles and weekly schedules. All use password `Doctor@123`:

| Doctor | Email | Specialty | City | Working days (30-min slots) |
| --- | --- | --- | --- | --- |
| Dr. Ananya Rao | `dr.ananya@medibook.local` | Orthopedics | Pune | Mon, Wed 10:00-14:00; Fri 15:00-19:00 |
| Dr. Rohan Kulkarni | `dr.rohan@medibook.local` | Neurology | Mumbai | Tue, Thu 09:00-13:00; Sat 10:00-14:00 |
| Dr. Priya Nair | `dr.priya@medibook.local` | Pediatrics | Bengaluru | Mon, Tue, Thu 16:00-20:00; Sat 09:00-13:00 |
| Dr. Vikram Singh | `dr.vikram@medibook.local` | ENT | Delhi | Mon, Fri 09:00-12:00; Wed 14:00-18:00 |
| Dr. Sneha Deshpande | `dr.sneha@medibook.local` | Gynecology | Nagpur | Tue, Fri 11:00-15:00; Wed 09:00-13:00; Sat 14:00-18:00 |

The V6 migration then gives every doctor working hours on all seven days: any day without hours gets 09:00-18:00 (30-minute slots, 13:00-14:00 lunch break), so every doctor has free slots every day.

These accounts are only for local demonstrations. Replace or remove them before any shared deployment.

## Run without Docker

Requirements: JDK 25, Maven 3.9+, Node 22+, and PostgreSQL 16. Maven runs on Java 25 while Maven compiles the application and tests for Java 21 bytecode. The backend uses Spring Boot 3.5.16, which supports Java 25.

1. Create a PostgreSQL database and user, then set `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, and `JWT_SECRET` in your environment. `JWT_SECRET` must contain at least 32 characters. `TIMEZONE` defaults to `Asia/Kolkata`.
2. Start the backend:

   ```sh
   cd backend
   mvn spring-boot:run
   ```

3. In another terminal start the UI:

   ```sh
   cd frontend
   npm install
   npm run dev
   ```

4. Open `http://localhost:5173`. Without Docker the backend listens on `localhost:8081` (override with `SERVER_PORT`) and Vite proxies API and Swagger requests there (override with `VITE_API_TARGET`); the production Nginx container proxies the same routes to the backend service. If you change `TIMEZONE` from its default, also set `VITE_TIMEZONE` to the same value for local Vite development.

## Tests and coverage

Run backend unit tests with `cd backend && mvn test`. The JaCoCo report is created at `backend/target/site/jacoco/index.html` after running `mvn verify`.

For browser tests, first start the application and wait for the services to become healthy:

```powershell
docker compose up --build -d
```

Then from `backend`, run Selenium tests against the running UI and API:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.4'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn -Pselenium verify
```

The Selenium profile runs the JUnit unit tests and the `*IT` browser tests in Chrome. `AppointmentBookingIT` logs in as the patient, asks the API which doctor has free slots (earliest date first), opens **View all doctors**, clicks that doctor's **View profile** button and books the first free slot, so it never opens a doctor without slots. If the UI calls the API directly (`VITE_API_URL`), the test detects it; override with `-Dmedibook.apiUrl=http://host:port/api`. Selenium Manager resolves the matching ChromeDriver. Override the frontend URL with `mvn -Pselenium -Dmedibook.baseUrl=http://localhost:5173 verify` if needed. Frontend production compilation uses `cd frontend && npm install && npm run build`.

## API outline
- `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`
- `GET /api/doctors?specialty=&location=&maxFee=`; paginated results are available with `page`, `size`, `sortBy` (`name`, `fee`, `experience`), and `direction`; `GET /api/doctors/{id}`
- `GET /api/doctors/{id}/availability?date=YYYY-MM-DD`
- `PUT /api/doctors/me/profile`, `PUT /api/doctors/me/availability`
- `POST /api/appointments`, `GET /api/appointments/me`, `GET /api/appointments/{id}`
- `PATCH /api/appointments/{id}/cancel`, `/reschedule`, and `/status`
- `GET /api/notifications`
- `GET /api/patients/me`, `PUT /api/patients/me`
- `GET /api/specialties`
- `GET /api/admin/dashboard`, `/doctors`, `/users`, paginated `/appointments`, `/audit`, and `/reports/trends`; create doctor with `POST /api/admin/doctors`, create/update specialties with `POST`/`PATCH /api/admin/specialties`; doctor verification at `PATCH /api/admin/doctors/{id}/verification?verified=true`; cancel an appointment with `PATCH /api/admin/appointments/{id}/cancel`

Pass JWTs as `Authorization: Bearer <token>`. Swagger UI documents the available operations and role boundaries.

Import `postman/MediBook.postman_collection.json` into Postman to try registration, login, doctor search/slots, appointment actions, and the admin dashboard. Use one of the demo roles in the table above to test role-specific endpoints.

## Known limits

- JWTs are short-lived bearer tokens. Refresh-token rotation and server-side revocation are not implemented; logout removes the token from the client.
- A real email provider and reminder scheduler are optional future integrations; booking and status changes produce in-app notifications now.
- Cancellation is allowed at least 24 hours before the visit by default. Rescheduling observes the same window.
- This demo has no payment flow and does not make clinical recommendations.
