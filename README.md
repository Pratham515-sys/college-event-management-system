# College Event Management System

A full-stack web application for managing college events: coordinators create events, admins approve them, students register (with an automatic waitlist), attendance is marked, and participation certificates are generated as PDFs that anyone can verify.

**Tech stack:** Java 17+ · Spring Boot 3.2 · Spring Security + JWT · Spring Data JPA (Hibernate) · MySQL 8 · OpenPDF · HTML/CSS/JavaScript single-page frontend · JUnit 5 + MockMvc + H2 for tests

---

## Features

| Role | What they can do |
|------|------------------|
| **Guest** | Browse and search approved events, view event details, gallery and reviews, verify a certificate number |
| **Student** | Sign up / log in, register for events (joins the waitlist when full), cancel, see attendance, give a 1–5★ rating with comments after attending, download PDF certificates, get notifications |
| **Coordinator** | Create, edit and cancel events (each new event goes to admin approval), view registrations, mark attendance (Present/Absent), issue certificates one by one or in bulk, upload event photos, read feedback |
| **Admin** | Dashboard statistics, approve or reject events with comments, manage categories, view all users and events, cancel any event, view approval history |

**Business rules handled automatically**
- Students only see and join events after an admin approves them.
- When an event is full, new registrations are **waitlisted**. When a registered student cancels, or the coordinator increases capacity, the next waitlisted students are promoted in first-come order and notified.
- Students can't register after the deadline or for cancelled/completed events.
- Attendance can be marked only on or after the event date. Certificates go only to students marked present, and feedback is accepted only from attendees, once per event.
- Past events are marked **COMPLETED** automatically (at startup and every night).
- Every important action creates an in-app notification. Email can optionally be enabled as well.
- Changing an event's date, time or venue notifies everyone registered. Cancelling an event notifies them too.

---

## How to run

### Prerequisites
- **JDK 17 to 21** (Spring Boot 3.2 supports Java through 21; `run.bat` prefers an installed JDK 21)
- **Maven 3.9+**
- **MySQL 8** running on `localhost:3306`

### 1. Configure the database password
Copy `secrets.properties.example` to `secrets.properties` (next to `pom.xml`) and set your MySQL password:
```properties
spring.datasource.password=your_mysql_password
```
`secrets.properties` is git-ignored, so the password never gets committed. The database `college_events` is created automatically.

### 2. Start the app
Double-click **`run.bat`** (recommended), or with JDK 21 selected run:
```bash
mvn -DskipTests package
java -jar target/events-1.0.0.jar
```
Then open **http://localhost:8080**.

> Use `java -jar` rather than `mvn spring-boot:run`: the latter fails when the project folder path contains non-English characters.

### 3. Log in with a demo account
On first start the app loads demo data (5 categories, events in different states, sample registrations, a certificate and feedback). It also ensures four approved upcoming demo events are available on every start, even when the database already contains older event records:

| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@college.edu` | `Admin@123` |
| Coordinator | `coordinator@college.edu` | `Coord@123` |
| Student | `student@college.edu` | `Student@123` |
| Student | `anita@college.edu` | `Student@123` |

The login page also has one-click buttons that fill these in.

---

## Suggested demo flow (about 5 minutes)

1. **Guest:** open the home page, then search and filter events. Open an event to see its details.
2. **Student** (`student@college.edu`): register for the *Cricket Tournament*. Open *My Registrations* → download the certificate for *AI in Healthcare*. Check the 🔔 notifications.
3. **Coordinator:** go to *Manage Events* → *Cloud Computing Workshop* (happening today) → mark both students **Present** → **Issue certificates**. Upload a photo in the *Images* tab; it becomes the event's cover. Create a new event, which waits for approval.
4. **Admin:** open the *Admin Panel* and approve the new event (and *Robotics Expo*). Look at the stats, categories and users.
5. **Verify:** copy a certificate number into *Verify Certificate* to show it's genuine.

### Resetting the demo data
To start from a clean demo, stop the app, drop the database, and start the app again:
```sql
DROP DATABASE college_events;
```
The full demo dataset is created when there are no events. Four named upcoming demo events are added if missing, and their dates move forward again after they become past events. To turn off demo seeding, set `app.seed-demo-data=false`.

---

## Running the tests
```bash
mvn test
```
The tests use an in-memory H2 database (no MySQL needed). They cover the full workflow (create → approve → register → waitlist promotion → attendance → certificate PDF → feedback) plus the security rules: admin self-registration is blocked, invalid tokens are handled, coordinators can only manage their own events, and path traversal on uploads is blocked.

---

## Project structure
```
src/main/java/com/college/events
├── config/        WebConfig (async email, scheduling)
├── controller/    REST controllers (/api/...) + UploadsController (serves images)
├── dto/           Request/response objects (entities are never exposed directly)
├── exception/     Custom exceptions + GlobalExceptionHandler (consistent JSON errors)
├── model/         JPA entities: User, Event, Category, EventApproval, EventRegistration,
│                  Attendance, Certificate, Feedback, Notification, EventImage
├── repository/    Spring Data JPA repositories
├── security/      JWT filter, JwtUtil, SecurityConfig, AuthBeansConfig
├── service/       Business logic (+ CertificatePdfGenerator, EmailService)
└── DataInitializer.java   Seeds admin, categories and demo data
src/main/resources
├── static/        Frontend (index.html, css/style.css, js/app.js)
└── application.properties
src/test/          Integration tests (H2)
```

### Database tables
`users`, `categories`, `events`, `event_approvals`, `event_registrations`, `attendance`, `certificates`, `feedback`, `notifications`, `event_images`. Hibernate creates them automatically (`ddl-auto=update`).

---

## REST API overview
All endpoints are under `/api`. Protected endpoints need the header `Authorization: Bearer <token>` (the token comes from login/register).

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| POST | `/auth/register` | Public | Sign up (STUDENT or COORDINATOR) |
| POST | `/auth/login` | Public | Log in, returns a JWT |
| GET | `/auth/me` | Logged in | Current user's profile |
| GET | `/events` · `/events/upcoming` · `/events/{id}` · `/events/category/{id}` | Public | Approved events (admins see all) |
| GET | `/events/my` | Coordinator | My events incl. approval status |
| POST · PUT · DELETE | `/events` · `/events/{id}` | Coordinator (DELETE: also Admin) | Create / update / cancel |
| GET · POST · DELETE | `/events/{id}/images[/{imageId}]` | GET public, others Coordinator | Event photos |
| POST · DELETE | `/registrations/events/{eventId}` · `/registrations/{id}` | Student | Register / cancel |
| GET | `/registrations/my` | Student | My registrations with attendance and certificate |
| GET | `/registrations/events/{eventId}` | Organizer / Admin | Registrations for an event |
| POST | `/attendance` | Organizer / Admin | Mark PRESENT / ABSENT |
| GET | `/attendance/events/{eventId}` · `/attendance/registrations/{id}` | Organizer / Admin / owner | Attendance records |
| POST | `/certificates/registrations/{id}` · `/certificates/events/{eventId}` | Organizer / Admin | Issue one / issue all |
| GET | `/certificates/my` | Student | My certificates |
| GET | `/certificates/{number}/pdf` | Owner / Organizer / Admin | Download PDF |
| GET | `/certificates/verify/{number}` | Public | Verify a certificate |
| POST | `/feedback` | Student (attendee) | Rate an event |
| GET | `/feedback/events/{id}` · `/feedback/events/{id}/rating` | Public | Reviews and average rating |
| GET · PUT | `/notifications` · `/notifications/unread-count` · `/notifications/{id}/read` · `/notifications/read-all` | Logged in | Notifications |
| GET · PUT | `/approvals/pending` · `/approvals` · `/approvals/{id}` | Admin | Review events |
| GET · POST · PUT · DELETE | `/categories[/{id}]` | GET public, others Admin | Categories |
| GET | `/admin/stats` · `/admin/users` | Admin | Dashboard |

Errors are always returned as JSON: `{"status": 400, "message": "...", "timestamp": "..."}`.

---

## Optional: email notifications
Notifications are always stored in the app. To also send them by email, add this to `secrets.properties` (for Gmail, use an [App Password](https://myaccount.google.com/apppasswords)):
```properties
app.mail.enabled=true
spring.mail.username=your_email@gmail.com
spring.mail.password=your_16_char_app_password
```
