# 🏥 CareFlow AI — Health Management System

A full-stack Hospital Management System featuring a **priority queue-based patient triage system** that intelligently orders patient treatment based on condition severity and demographic factors.

## ✨ Features

### Core - Priority Queue Triage
- Patients are assigned priority scores based on severity (Critical: +40, High: +30, Medium: +20, Low: +10)
- Age-based bonuses: Elderly (60+): +15, Pediatric (≤5): +10
- Real-time queue position tracking for patients
- Automatic queue reordering on new admissions

### Patient Management
- Register patients with severity assessment
- View prioritized patient queue
- Track patient status (Waiting → In Treatment → Discharged)
- Search patients across multiple fields

### Doctor Management
- Add, edit, and remove doctors
- Track specializations and availability
- Assign doctors to appointments

### Appointment System
- Book appointments with available doctors
- View and manage appointment schedules
- Complete or cancel appointments

### Admin Dashboard
- Real-time statistics (total, waiting, in-treatment, discharged)
- Recent admissions overview
- Full system management capabilities

### Dual Authentication
- **Admin**: Username/password login with BCrypt security
- **Guest**: Name-based session for patients to check queue status

## 🛠️ Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Spring Boot 3.2.0 (Java 17) |
| Database | MySQL 8.0 |
| ORM | Spring Data JPA / Hibernate |
| Frontend | HTML5, CSS3, Vanilla JavaScript |
| Auth | BCrypt + HTTP Sessions |
| Build | Apache Maven |

## 📁 Project Structure

```
HMS/
├── src/main/java/com/hms/
│   ├── config/          # App configuration, data seeder, CORS, exception handler
│   ├── controller/      # REST API controllers
│   ├── dto/             # Request/Response DTOs with validation
│   ├── model/           # JPA entity models
│   ├── repository/      # Spring Data JPA repositories
│   └── service/         # Business logic layer
├── public/              # Frontend SPA
│   ├── css/             # Stylesheets
│   ├── js/              # JavaScript modules
│   └── index.html       # App shell
├── database/
│   └── schema.sql       # Database schema & seed data
└── pom.xml              # Maven dependencies
```

## 🚀 Getting Started

### Prerequisites
- Java 17+
- MySQL 8.0+
- Maven 3.8+ (or use the included Maven wrapper)

### Setup (Windows + IntelliJ IDEA)

1. **Extract the ZIP** to a normal folder (avoid opening the outer ZIP/download folder).
2. In IntelliJ IDEA, choose **File → Open** and select this project folder — the folder containing `pom.xml`. Do not open a parent folder.
3. If prompted, choose **Open as Project** and allow IntelliJ to import/reload Maven dependencies. Set **Project SDK** and **Maven importer JDK** to Java 17.
4. **Configure MySQL.** Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in the environment. The application does not update the schema at startup. For a new database, review and run `database/schema.sql`; for an existing database, back it up, resolve scheduled appointment slot conflicts using the preflight query, and apply `database/migrations/V1__careflow_integrity.sql` and `database/migrations/V2__careflow_ai_faq.sql`.
5. **Provision an administrator and OTP delivery.** Set `HMS_ADMIN_USERNAME` and `HMS_ADMIN_PASSWORD` (at least 12 characters) before the first run. The configured account is created with BCrypt; no default admin password exists. Use the `local` Spring profile only for mock OTP development. For Twilio, set `OTP_PROVIDER=twilio`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, and `TWILIO_FROM_NUMBER` as secrets. Phone numbers currently use Indian 10-digit format.
6. **Configure the assistant (optional).** Set `OPENAI_API_KEY` and `CARE_AI_MODEL`; optionally set `CARE_AI_BASE_URL`. The key remains on the backend. Without these values, approved FAQ answers are returned as cited excerpts; no-context questions use a safe fallback. For the synthetic FAQ bulk-approval button in a local demo, set `CARE_AI_DEMO_APPROVAL_ENABLED=true` while the `local` profile is active.
7. **Run in IntelliJ:** open `src/main/java/com/hms/HmsApplication.java` and click Run beside `main`, or run `spring-boot:run` from Maven.
8. Open `http://localhost:3000`.

**Windows command-line option:** run `START.bat`, or run `mvnw.cmd spring-boot:run` in this folder. The included launcher uses installed Maven if available; otherwise it downloads Maven 3.9.6. The first run also needs internet access to download project dependencies.

**Troubleshooting:** if IntelliJ reports `package jakarta.validation does not exist`, confirm the Maven project has reloaded successfully. `spring-boot-starter-validation` is already declared in `pom.xml`; do not add it a second time. If startup reaches the datasource and fails, check the MySQL service and credentials rather than changing Java source files.

### Administrator and OTP setup

There are no default administrator credentials. Provision the first admin with `HMS_ADMIN_USERNAME` and `HMS_ADMIN_PASSWORD`. The local OTP mock is active only with the `local` profile and returns its generated code to the local UI; OTPs are never logged. Production OTP delivery uses Twilio when `OTP_PROVIDER=twilio`; without a configured provider, phone verification fails closed.

## 🔌 API Endpoints

### Authentication
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/login` | Admin login |
| POST | `/api/auth/guest` | Guest session |
| POST | `/api/auth/logout` | Logout |
| GET | `/api/auth/status` | Session status |

### Patients
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/patients` | List all (priority sorted) |
| POST | `/api/patients` | Register new patient |
| GET | `/api/patients/search` | Search patients |
| GET | `/api/patients/my-position` | Guest queue position |
| PUT | `/api/patients/{id}/treat` | Move to treatment |
| PUT | `/api/patients/{id}/discharge` | Discharge patient |

### Doctors
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/doctors` | List all doctors |
| POST | `/api/doctors` | Add doctor |
| PUT | `/api/doctors/{id}` | Update doctor |
| DELETE | `/api/doctors/{id}` | Remove doctor |

### Appointments
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/appointments` | List all appointments |
| POST | `/api/appointments` | Book appointment |
| GET | `/api/appointments/my` | Guest appointments |
| PUT | `/api/appointments/{id}/complete` | Mark completed |
| PUT | `/api/appointments/{id}/cancel` | Cancel appointment |

### Dashboard
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/dashboard/stats` | System statistics |

## 🧮 Priority Queue Algorithm

```
Priority Score = Severity Score + Age Bonus

Severity Scores:
  Critical → 40 points
  High     → 30 points
  Medium   → 20 points
  Low      → 10 points

Age Bonuses:
  Age ≥ 60 (Elderly)    → +15 points
  Age ≤ 5  (Pediatric)  → +10 points

Queue Order: Highest score first, then earliest admission time
```

## 📝 Architecture Highlights

- **Service Layer Pattern**: Clean separation between controllers (web layer) and services (business logic)
- **DTO Validation**: Input validation using Jakarta Bean Validation annotations
- **Global Exception Handler**: Centralized error handling via `@ControllerAdvice`
- **Priority Queue via SQL**: Efficient priority ordering using indexed database queries
- **SPA Frontend**: Hash-based routing with modular JavaScript architecture
- **Glassmorphic UI**: Modern dark theme with glassmorphism, smooth animations, and responsive design

## 🔧 Local development

Provide database and administrator credentials through environment variables. Do not place them in source files. Enable the local OTP mock with:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local        # Linux/Mac
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"  # Windows
```
In IntelliJ: Run/Debug Configurations → your app → Active profiles: `local`.

## 📤 Pushing to GitHub

The database credential previously committed in `application.properties` must be rotated before deployment.

```bash
git init
git add .
git commit -m "Initial commit: Hospital Management System - Spring Boot, MySQL"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/hospital-management-system.git
git push -u origin main
```
If a remote already exists from before, check it first with `git remote -v`
and update it with `git remote set-url origin <new-url>` instead of adding.

If GitHub rejects your password on push, generate a **Personal Access Token**
(GitHub → Settings → Developer settings → Personal access tokens → Tokens
(classic) → check the `repo` scope) and paste that in as the password instead.

## ☁️ Free demo deployment (Render + TiDB Cloud Starter)

The repository includes a Render Blueprint at `render.yaml`. This choice preserves the Java/Spring Boot and MySQL-compatible stack: Render runs the existing Dockerfile, and TiDB Cloud Starter provides the MySQL-compatible database. Vercel's official function runtimes do not include Java/Spring Boot, so Vercel is not the recommended host for this application.

1. Push the project to GitHub and connect that repository to Render.
2. Create a TiDB Cloud Starter **MySQL-compatible** instance. Apply the reviewed database scripts to its schema before the first app start: run `database/schema.sql` for an empty database, then apply V1 and V2 in order. For an existing database, back it up, follow V1's preflight checks, and apply V1 then V2. Check the TiDB compatibility documentation and verify these SQL migrations against the created Starter instance before using it.
3. In Render, create a Blueprint from `render.yaml`. It prompts for database credentials, an admin username/password, Twilio fields, and the optional LLM credentials. Configure `DB_URL` with the TiDB host, port, database, and required TLS options shown by TiDB. Do not put secret values in this file or in Git.
4. Patient OTP is intentionally fail-closed when `OTP_PROVIDER=none`. To enable patient logins, configure a real OTP provider and its server-side secrets. Do not use the local mock OTP profile on a public service.
5. Review all environment variables and the expected spend/quotas in both provider dashboards before enabling **Manual Deploy**. The blueprint sets `autoDeploy: false` so a later push does not publish automatically.

This is for a **demo with synthetic patient data only**, not production healthcare records. Render Free web services sleep after 15 minutes idle, can take about a minute to wake, have ephemeral local files, and Render says Free instances are not for production. TiDB Cloud Starter has a monthly free quota (currently 5 GiB row storage, 5 GiB columnar storage, and 50 million request units); over-quota requests are throttled or denied while the instance remains on the free setting. Free availability and limits may change. The app also keeps sessions in the web process, so a restart or scale-out logs users out. Production requires a security/privacy review, real clinic-approved FAQ content, production SMS, database backup/retention policy, and durable/shared session handling.

References: [Render Free instance limits](https://render.com/docs/free), [Render Blueprint specification](https://render.com/docs/blueprint-spec), [TiDB Cloud Starter FAQ and quota](https://docs.pingcap.com/tidbcloud/serverless-faqs/), [TiDB MySQL compatibility](https://docs.pingcap.com/tidbcloud/mysql-compatibility/), [Vercel function runtimes](https://vercel.com/docs/functions/runtimes).

## CareFlow AI assistant (RAG implementation)

```mermaid
flowchart LR
  FAQJSON[FAQ JSON] --> Validate[Validate and idempotently seed]
  Validate --> MySQL[(assistant_faq)]
  Admin[Admin review and approval] --> MySQL
  User[Authenticated question] --> Retrieve[Normalize, score and threshold]
  MySQL --> Retrieve
  Retrieve -->|Evidence found| Ground[Grounded response and citations]
  Retrieve -->|No evidence| Fallback[Safe no-context fallback]
  Ground --> LLM[Backend-only LLM, if configured]
  Ground --> UI[Chat with source titles and IDs]
  Fallback --> UI
```

The assistant's first RAG slice stores FAQs in the `assistant_faq` MySQL table. On first startup it validates and imports `src/main/resources/knowledge/careflow_ai_rag_faq.json` without overwriting existing approvals. The supplied records are synthetic and start pending in normal profiles. Only approved records enter retrieval. The transparent baseline normalizes tokens, scores title/question/keyword matches, applies a minimum threshold, and returns source IDs and titles. If no FAQ passes the threshold, the API returns a safe fallback without calling the LLM. When no LLM key is configured, it returns the retrieved FAQ text verbatim with citations.

Apply `database/migrations/V2__careflow_ai_faq.sql` after V1 before starting the updated application. The migration creates only the FAQ table; it does not alter patient or appointment records. Admins can review and approve individual entries in **Assistant FAQ Approval**. The bulk demo approval action appears only when the `local` profile is active and `CARE_AI_DEMO_APPROVAL_ENABLED=true`; the UI labels these synthetic entries as demo content. Do not use these sample entries as verified clinic policy in production. Populate and approve clinic-reviewed content first.

### Assistant API

`POST /api/assistant/ask` requires an authenticated session and CSRF token. Example request:

```json
{"question":"How do I book an appointment?"}
```

The response includes `answer`, `grounded`, and `sources` (`id`, `title`, `category`, `source`, `demoContent`, and retrieval score). It returns a safe fallback with an empty source list when approved evidence is missing. The FAQ review routes are admin-only:

- `GET /api/assistant/admin/faqs?status=pending|approved|all`
- `PUT /api/assistant/admin/faqs/{id}/approval` with `{"approved":true}` or `false`
- `POST /api/assistant/admin/faqs/approve-all-demo` (local profile only, with the demo approval flag)

Assistant requests are limited per HTTP session and the LLM request has connection/read timeouts. Logs include request IDs, retrieval IDs, latency, and provider error type; they omit the question text and patient data.

### RAG evaluation

`src/test/resources/ai/rag-evaluation.json` contains labelled FAQ, no-match, injection, fabricated-schedule, and privacy-boundary queries. `FaqRetrievalEvaluationTest` reports Precision@3, Recall@3, and no-match correctness. Unit tests also cover relevant retrieval, unapproved filtering, insufficient-context fallback, conflicting retrieved excerpts, and clinical-assessment refusal. These are retrieval-level evaluations; they do not claim a live LLM's answer is correct.

### Current AI limits

This implementation uses a deterministic intent baseline (`FAQ_QUERY`, `FIND_DOCTOR`, `CHECK_AVAILABILITY`, `PREPARE_BOOKING`, `UNKNOWN`) with extracted specialty/date/time preferences and missing fields. It can list doctors from the database, but does not yet implement database-backed doctor schedules, actual slot options, or AI-prepared booking confirmations. Availability requests explicitly report that a schedule must be configured; the assistant never invents slots. The current booking form remains authoritative and booking still requires explicit form submission and server validation. Embedding retrieval/vector storage is deferred until the baseline is measured.

## 📄 License

This project is for educational purposes.