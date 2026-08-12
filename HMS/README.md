# 🏥 Hospital Management System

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

### Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/hospital-management-system.git
   cd hospital-management-system
   ```

2. **Configure database**
   ```bash
   # Set your MySQL password as an environment variable
   export DB_PASSWORD=your_mysql_password    # Linux/Mac
   set DB_PASSWORD=your_mysql_password       # Windows CMD
   $env:DB_PASSWORD="your_mysql_password"    # PowerShell
   ```
   The database `hms_db` will be created automatically on first run.

3. **Run the application**
   ```bash
   ./mvnw spring-boot:run          # Linux/Mac
   .\mvnw.cmd spring-boot:run      # Windows
   ```

4. **Open in browser**
   ```
   http://localhost:3000
   ```

### Default Admin Credentials
| Field | Value |
|-------|-------|
| Username | `admin` |
| Password | `admin123` |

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

## 🔧 Local development with your real password

`application.properties` uses placeholders (`${DB_PASSWORD:root}`) so no
real credentials are ever committed to Git. For local runs, your actual
MySQL password lives in `src/main/resources/application-local.properties`
(already created for you, already in `.gitignore` — it will never be pushed).

Run with the `local` profile active so Spring Boot picks it up:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local        # Linux/Mac
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"  # Windows
```
In IntelliJ: Run/Debug Configurations → your app → Active profiles: `local`.

## 📤 Pushing to GitHub

This project previously had real database credentials hardcoded in
`application.properties` — that's now fixed (see above), so it's safe to push.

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

## ☁️ Deploying (Render)

1. Push this repo to GitHub (above).
2. Render.com → New → Web Service → connect the repo. Render auto-detects
   the included `Dockerfile`.
3. Provision a managed MySQL database (Render, Railway, or PlanetScale all
   have free/low-cost tiers).
4. Set these environment variables on the Render web service:
   - `DB_URL` = `jdbc:mysql://<host>:<port>/<dbname>?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
   - `DB_USERNAME`
   - `DB_PASSWORD`
5. Deploy. Also **change the default admin password** (`admin` / `admin123`)
   before sharing the live link with anyone — check `DataInitializer.java`
   for where it's seeded, or add a way to change it after first login.

## 📄 License

This project is for educational purposes.
