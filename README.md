# ClinicOps — Clinic Appointment Ops

Java + MySQL outpatient appointment system for clinics / small hospitals.

**Solves:** WhatsApp/diary double-booking, walk-in queue chaos, no shared reception board, no-show tracking.

## Stack
- Java 21, Spring Boot 4, Spring Security, Thymeleaf
- MySQL 8 (prod) / H2 MySQL-mode (local)
- Flyway migrations

## Quick start (local, no Docker)
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw spring-boot:run
```
Open http://localhost:8080

### Demo logins (password: `password`)
| Role | Email |
|------|-------|
| Admin | `admin@carefirst.local` |
| Reception | `reception@carefirst.local` |
| Doctor | `dr.sharma@carefirst.local` |

Public booking: http://localhost:8080/book/carefirst

## MySQL / deploy profile
```bash
# with Docker Compose (app + MySQL)
docker compose up --build
```

Or point prod env vars:
- `SPRING_PROFILES_ACTIVE=prod`
- `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`
- `APP_BASE_URL`, optional mail + `REMINDER_ENABLED=true`

## MVP features
- Public doctor/slot booking
- Transactional slot lock (`active_slot_key` unique constraint)
- Reception day board, phone booking, walk-in tokens
- Doctor day list + status updates
- Admin departments/doctors + daily stats
- Optional day-before email reminders
