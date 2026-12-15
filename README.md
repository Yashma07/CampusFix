# CampusFix – Smart Campus Issue Reporting & Maintenance Management System

**CampusFix** is a full-stack **Java + Spring Boot + MySQL** SaaS platform where college students report campus infrastructure issues, maintenance staff track and resolve assigned tickets, and administrators monitor analytics, assign teams, manage categories, and demonstrate core Computer Science & Data Structures concepts.

---

## Key Features

- **Modern SaaS UI**: Dark navy sidebar, light-grey workspace, electric blue & teal accents, responsive layout, interactive Campus Building Map, and category/building analytics charts.
- **Role-Based Security (Spring Security + BCrypt)**: Separate portals and strict access rules for `STUDENT`, `STAFF`, and `ADMIN`.
- **Smart Priority Engine (`PriorityService`)**: Automatically calibrates priority (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) and numeric score (`10–100`) from category severity weight, student urgency, and safety keywords (e.g., *sparking*, *flooding*, *leak*).
- **Live Duplicate Detection (`DuplicateDetectionService`)**: Checks open complaints in the same category and building/room via `/api/complaints/check-duplicates` while typing.
- **Transactional Audit Trail & Notifications**: Every submission, staff assignment, priority override, and status transition updates `complaint_history` and triggers user notifications atomically (`@Transactional`).
- **Admin Analytics & Reports**: Total/Pending/Resolved/High-Priority counts, Average Resolution Time, Category & Building bar charts, printable report view, and CSV export (`/admin/reports/csv`).
- **Technical Insights (`/admin/technical-insights`)**: Educational demonstrations of Java OOP, Linear vs. Binary Search, QuickSort, Hash-Based Lookup (`M = 7` buckets), Database Indexing, Client-Server Request Flow, and the Complaint Status State Machine.

---

## Technology Stack

- **Backend**: Java 21 bytecode target (runs on JDK 21 / JDK 25), Spring Boot 3.4.5, Spring Web MVC, Spring Security, Spring Data JPA
- **Frontend**: HTML5, Thymeleaf, CSS3, Vanilla JavaScript
- **Database**: MySQL 8+ (`campusfix_db`)
- **Build Tool**: Apache Maven (includes Maven Wrapper `mvnw.cmd` / `./mvnw`)

---

## Project Folder Structure

```text
CampusFix/
├── pom.xml
├── mvnw / mvnw.cmd
├── database/
│   └── campusfix_db.sql
├── src/
│   ├── main/
│   │   ├── java/com/campusfix/
│   │   │   ├── CampusFixApplication.java
│   │   │   ├── config/          # SecurityConfig, WebConfig, DataSeeder
│   │   │   ├── controller/      # Auth, Student, Staff, Admin, Detail, GlobalExceptionHandler
│   │   │   ├── model/           # User, Student, Staff, Category, Complaint, Assignment, History, Notification
│   │   │   ├── repository/      # Spring Data JPA Repositories
│   │   │   └── service/         # ComplaintService, PriorityService, DuplicateDetectionService, AnalyticsService, TechnicalInsightsService
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/css/style.css
│   │       ├── static/js/app.js
│   │       ├── static/images/samples/
│   │       └── templates/       # Thymeleaf views (student/, staff/, admin/, fragments/)
│   └── test/                    # Spring Boot + MockMvc integration tests
└── README.md
```

---

## Prerequisites & Installation

1. **Java JDK 21 or newer** (JDK 25 is already installed on this machine).
2. **MySQL 8.0+ / XAMPP MySQL**:
   - If MySQL is not installed yet, install **MySQL Community Server** (from `dev.mysql.com`) or **XAMPP** (from `apachefriends.org`) and start the MySQL service on port `3306`.
   - Update `src/main/resources/application.properties` if your MySQL `root` user has a password:
     ```properties
     spring.datasource.username=root
     spring.datasource.password=YOUR_PASSWORD
     ```
3. **Database Initialization**:
   - Option A (Recommended): Import `database/campusfix_db.sql` in **MySQL Workbench** or **phpMyAdmin**.
   - Option B (Automatic): Ensure MySQL is running — Spring Boot is configured with `createDatabaseIfNotExist=true`, `ddl-auto=update`, and `DataSeeder`, which automatically creates `campusfix_db` tables and seeds sample users, categories, complaints, history, and notifications on first startup!

---

## Running the Application

Open a terminal inside the `CampusFix/` directory and run:

**Windows (PowerShell / CMD):**
```powershell
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**
```bash
./mvnw spring-boot:run
```

Then open in your browser:
```text
http://localhost:8080
```

To run the automated test suite (uses an isolated H2 in-memory test profile so tests run even without a live MySQL server):
```powershell
.\mvnw.cmd test
```

---

## Sample Login Credentials

| Role | Email | Password |
| :--- | :--- | :--- |
| **Administrator** | `admin@campusfix.edu` | `Admin@123` |
| **Maintenance Staff 1** | `karthik.staff@campusfix.edu` | `Staff@123` |
| **Maintenance Staff 2** | `meena.staff@campusfix.edu` | `Staff@123` |
| **Maintenance Staff 3** | `suresh.staff@campusfix.edu` | `Staff@123` |
| **Student 1** | `aarav@campusfix.edu` | `Student@123` |
| **Student 2** | `priya@campusfix.edu` | `Student@123` |
| **Student 3** | `rohan@campusfix.edu` | `Student@123` |

---

## College Demonstration Script

1. **Student Workflow**: Log in as `aarav@campusfix.edu` (`Student@123`). Submit a complaint in *ISE & CSE Block B*, Room `B-204` to observe **live duplicate detection** and automatic **priority calibration**.
2. **Admin Assignment & Analytics**: Log in as `admin@campusfix.edu` (`Admin@123`). View Category/Building charts, assign a complaint to `Karthik Rao`, and explore **Technical Insights** (`/admin/technical-insights`) to demonstrate Java OOP, Linear vs. Binary Search, QuickSort, Hash Buckets, and State Transitions.
3. **Staff Resolution**: Log in as `karthik.staff@campusfix.edu` (`Staff@123`), open **Assigned Tasks**, move a ticket to `In Progress`, and mark it `Resolved` with resolution notes.

---

## Deploying Online to Render (Public Access)

CampusFix includes a multi-stage `Dockerfile`, `render.yaml` Blueprint, and `application-prod.properties` for cloud hosting:

1. Push the `CampusFix/` folder to a GitHub repository.
2. Sign in to [render.com](https://render.com) with GitHub.
3. Click **New + &rarr; Blueprint** and select your repository. Render reads `render.yaml` to create:
   - A free managed PostgreSQL database (`campusfix-db`)
   - A Docker web service (`campusfix`) running with `SPRING_PROFILES_ACTIVE=prod`
4. Click **Apply** and wait for the Docker build and deployment to turn **Live**.
5. *(Alternative — Cloud MySQL)*: Set `SPRING_PROFILES_ACTIVE=prod`, `DB_URL=jdbc:mysql://<host>:3306/campusfix_db`, `DB_USERNAME`, `DB_PASSWORD`, and `DB_DRIVER=com.mysql.cj.jdbc.Driver` in Render's Environment tab.

