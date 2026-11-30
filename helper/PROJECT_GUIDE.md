# How to Run the Project

MediBook is a React/Vite frontend, a Spring Boot 3.5.16 backend, and a PostgreSQL 16 database. Maven runs on Java 25 and compiles Java 21 bytecode. The checked-in `README.md`, `docker-compose.yml`, `backend/pom.xml`, `backend/src/main/resources/application.yml`, and frontend `package.json` provide the setup details below.

## Option A: Run the full application with Docker Compose

**Prerequisite:** Docker Desktop with Docker Compose v2, running.

1. Open PowerShell in the repository root (`D:\SoftwareTestingProject`). Copy the example environment file:

   ```powershell
   Copy-Item .env.example .env
   ```

   The checked-in values are for local development. For any shared environment, set a unique database password and replace `JWT_SECRET` with a random secret of at least 32 characters. Optional email settings are `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `EMAIL_ENABLED`, and `EMAIL_FROM`. Email is disabled by default.

2. Build and start PostgreSQL, the backend, and the frontend:

   ```powershell
   docker compose up --build
   ```

   Keep this terminal open to see service logs. Compose waits for the database and backend health checks before starting dependent services. Flyway applies the database migrations automatically at backend startup; PostgreSQL data persists in the `medibook-db` volume.

3. Open the application at <http://localhost:5173>. The backend is published at port 8080. Check <http://localhost:8080/actuator/health> for backend health and <http://localhost:5173/swagger-ui/index.html> for API documentation.

4. For local demonstration sign-in, the V2 migration seeds `admin@medibook.local`, `patient@medibook.local`, `doctor@medibook.local`, and `doctor2@medibook.local`; each has password `password`. These accounts are not suitable for a shared deployment.

5. Stop the services with `Ctrl+C`, then run:

   ```powershell
   docker compose down
   ```

   To also delete the persisted local database and its sample data, run `docker compose down -v` instead.

## Option B: Run backend and frontend directly

**Prerequisites:** JDK 25, Maven 3.9+, Node.js 22+, npm, and PostgreSQL 16. In PowerShell, point Maven to the installed JDK 25 before running it (adjust the directory if your JDK is installed elsewhere):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.4'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
mvn -version
```

`mvn -version` should report Java 25. The Maven compiler still emits Java 21 bytecode. Start PostgreSQL and create a database and user. For example, in `psql` as a database administrator:

```sql
CREATE USER medibook WITH PASSWORD 'medibook';
CREATE DATABASE medibook OWNER medibook;
```

Flyway migrations run automatically when the backend starts; do not manually create the application tables.

1. In a PowerShell terminal at the repository root, set the environment variables for that terminal session (adjust database credentials if needed):

   ```powershell
   $env:DATABASE_URL = 'jdbc:postgresql://localhost:5432/medibook'
   $env:DATABASE_USER = 'medibook'
   $env:DATABASE_PASSWORD = 'medibook'
   $env:JWT_SECRET = 'replace-with-a-random-secret-of-at-least-32-characters'
   $env:FRONTEND_ORIGIN = 'http://localhost:5173'
   $env:TIMEZONE = 'Asia/Kolkata'
   ```

   The backend also accepts `CANCELLATION_HOURS` (defaults to 24), and optional mail settings `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `EMAIL_ENABLED` (defaults to false), and `EMAIL_FROM`. The backend's Hibernate JDBC and JSON handling use UTC; the application timezone defaults to `Asia/Kolkata`. If you change `TIMEZONE`, set `VITE_TIMEZONE` to the same value for Vite development.

2. In that terminal, start the backend:

   ```powershell
   Set-Location backend
   mvn spring-boot:run
   ```

   Wait for Spring Boot to finish starting. Leave this terminal running.

3. Open a second PowerShell terminal at the repository root and start the frontend:

   ```powershell
   Set-Location frontend
   npm install
   npm run dev
   ```

4. Open <http://localhost:5173>. Vite proxies API and Swagger requests to the backend at `localhost:8080`. Use the health and Swagger URLs given in Option A to verify backend availability and browse the API.

## Verify, build, and test

- With Docker Compose, `docker compose ps` should show PostgreSQL and backend as healthy and frontend running. Then load the frontend and backend health URL in a browser.
- For a backend test run, from the repository root use `Set-Location backend; mvn test` (or run `mvn test` from `backend`).
- For the JaCoCo report, from `backend` run `mvn verify`; the configured JaCoCo 0.8.15 report path is `backend/target/site/jacoco/index.html` relative to the repository root.
- For Selenium UI tests, install Chrome or Chromium and start the full app from the repository root with `docker compose up --build -d`. Confirm `docker compose ps` shows services running and that `http://localhost:5173` opens before running Maven. In the same PowerShell session used for Maven, select Java 25 and run the profile from `backend`:

  ```powershell
  $env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.4'
  $env:Path = "$env:JAVA_HOME\bin;$env:Path"
  mvn -version
  Set-Location D:\SoftwareTestingProject\backend
  mvn -Pselenium verify
  ```

  `mvn -version` should identify Java 25. The tests use headless Chrome and the seeded patient account. Selenium Manager resolves the matching driver. The test waits up to 45 seconds for the frontend and then reports a direct startup hint if it cannot connect. Override the frontend URL with `-Dmedibook.baseUrl=http://localhost:5173` if needed. Selenium covers the browser workflow; it does not start PostgreSQL or the application itself.
- For a frontend production build, from `frontend` run `npm install` and `npm run build`.
- The repository's Postman collection is `postman/MediBook.postman_collection.json`; import it into Postman to exercise the documented API requests.

# How My Syllabus Is Covered in This Project

The statuses below reflect files present in this repository. “Partially covered” means there is related implementation or tooling, but the repository does not document or provide all of the practical's expected evidence. Test outcomes below distinguish the local validation run from the final Maven configuration; no coverage percentage is inferred.

| Practical | Status | Repository evidence |
| --- | --- | --- |
| Manual Testing (4 Hours) | Partially covered | `postman/MediBook.postman_collection.json`; `README.md` API outline and demo account instructions |
| Testing Using JUnit (4 Hours) | Partially covered | `backend/src/test/java/com/medibook/service/AuthServiceTest.java`, `AppointmentServiceTest.java`, and `DoctorServiceTest.java`; test dependencies in `backend/pom.xml` |
| Explore JaCoCo (4 Hours) | Partially covered | JaCoCo Maven plugin in `backend/pom.xml`; report instructions in `README.md` |
| Test Case Design (4 Hours) | Partially covered | Scenario-based test methods in the three service test classes above |
| Testing Using Selenium (4 Hours) | Partially covered | `backend/src/test/java/com/medibook/selenium/AppointmentBookingIT.java`; Selenium profile and dependency in `backend/pom.xml` |

## Manual Testing (4 Hours) — Partially covered

**Evidence:** `postman/MediBook.postman_collection.json` contains requests for manual API exploration. `README.md` describes importing that collection, using demo accounts, and the main authentication, doctor, appointment, notification, and administration API routes.

**Covered:** A tester can manually send API requests and try role-specific flows using the seeded local accounts. This supports hands-on API testing.

**Missing:** The repository does not include a written manual test plan or test-case execution record, expected-versus-actual results, defect log, or evidence of completed manual test runs. The presence of the collection alone does not show that its requests were executed.

## Testing Using JUnit (4 Hours) — Partially covered

**Evidence:** `backend/pom.xml` includes `spring-boot-starter-test` and `spring-security-test`. The JUnit 5/Mockito tests are:

- `AuthServiceTest`: invalid credentials return a generic unauthorized response, inactive users cannot log in, and self-registration cannot create a doctor account.
- `AppointmentServiceTest`: successful booking and notification creation, rejection of an occupied slot, denial of access to another patient's appointment, cancellation outside the notice window, and rejection of an invalid status transition.
- `DoctorServiceTest`: overlapping working periods are rejected.

**Covered:** These are focused service-layer unit tests using Mockito mocks and JUnit assertions. The build keeps Java 21 as the compiler release while Maven runs on Java 25. Mockito 5.20.0 and Byte Buddy 1.17.8 replace the versions that could not instrument classes when the earlier build ran on Java 25. Run the tests with `cd backend && mvn test` after setting `JAVA_HOME` as shown above.

**Missing:** No checked-in service tests demonstrate actual concurrent database booking requests, controller-level authorization, or all requested flows such as registration success, availability retrieval, and rescheduling. In the latest `mvn -Pselenium verify` output supplied for this project, all nine service tests passed with the final dependency configuration. That Maven process reported Java 26.0.2, so it does not verify the requested Java 25 runtime. A separate attempt to run Maven after selecting Java 25 could not start because Maven tried to create its local repository at `C:\.m2\repository` and was denied access.

## Explore JaCoCo (4 Hours) — Partially covered

**Evidence:** `backend/pom.xml` configures `org.jacoco:jacoco-maven-plugin` version `0.8.15`, attaches its agent during the test lifecycle, and binds report generation to Maven's `verify` phase. `README.md` specifies `mvn verify` and `backend/target/site/jacoco/index.html`.

**Covered:** The project is configured to collect coverage during Maven tests and produce an HTML report when `mvn verify` completes successfully.

**Missing:** The earlier local report at `backend/target/site/jacoco/index.html` was generated with cached JaCoCo 0.8.12 and is not evidence for the configured JaCoCo 0.8.15 version. In the latest verify output, JaCoCo 0.8.15 attached its agent, but Maven stopped in the test phase due to Selenium errors, before the report goal ran. A successful `mvn verify` is still required to generate and review the definitive report. No coverage percentage is claimed here.

## Test Case Design (4 Hours) — Partially covered

**Evidence:** The `@Test` methods in `AuthServiceTest`, `AppointmentServiceTest`, and `DoctorServiceTest` name concrete conditions and assert expected outcomes, including invalid credentials, occupied slots, access denial, invalid status transitions, and overlapping availability periods.

**Covered:** Test code captures several positive and negative service scenarios and uses assertions and Mockito verification to check behavior.

**Missing:** No separate test-case specification or matrix is present. There is no documented systematic equivalence partitioning, boundary-value analysis, decision table, or broader traceability from requirements to cases. The existing test methods are evidence of some case design, not proof that the full syllabus practical is complete.

## Testing Using Selenium (4 Hours) — Partially covered

**Evidence:** `backend/src/test/java/com/medibook/selenium/AppointmentBookingIT.java` uses Selenium WebDriver, Chrome in headless mode, explicit waits, and JUnit tests for patient login and booking an available appointment through the UI. The `selenium` Maven profile in `backend/pom.xml` includes `*IT.java` tests and accepts `medibook.baseUrl` to target the running frontend; the default is `http://localhost:5173`.

**Covered:** The tests exercise the UI login flow and appointment booking workflow against the running frontend/backend. Selenium Manager is used by `ChromeDriver` to resolve ChromeDriver.

**Missing:** These are two basic browser scenarios, not a complete UI regression suite. They require the Compose application and seeded demo patient to be available. In the latest run, both tests reached the login form, but the request returned HTTP 403; the nine service tests passed. The backend's checked-in `SecurityConfig` permits `/api/auth/**` and disables CSRF, so this response does not match the current source configuration. Rebuild/recreate the Compose backend and verify the running backend directly before treating this as an application-code failure. The Maven process reported Java 26.0.2, not Java 25, and the end-to-end tests have not passed. The Selenium test now reports the login toast and checks frontend reachability before launching Chrome.
