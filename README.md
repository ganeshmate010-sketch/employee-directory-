# Employee Directory – OS3 Infotech Technical Assignment

A Java Spring Boot + MySQL full-stack Employee Directory application implementing **Assignment 2: Employee Directory**, including all required features, repeatable Flyway database migrations, structured API validation/error handling, sorting, CSV export, and automated integration tests.

## Technology Stack
- **Backend:** Java 17+, Spring Boot 3.4.5, Spring Web (REST API), Spring Data JPA / Hibernate, Bean Validation
- **Database & Migrations:** MySQL 8+ with Flyway migrations (plus an H2 `MODE=MySQL` profile for offline demo & automated tests)
- **Frontend:** HTML5, CSS3, Bootstrap 5, Vanilla JavaScript
- **Build & Testing:** Maven Wrapper (`mvnw` / `mvnw.cmd`), JUnit 5, Spring MockMvc

## Implemented Features
### Core Requirements
- Employee fields: `name`, `email`, `jobTitle`, `department`, `joiningDate`, `activeStatus`, plus `createdAt` / `updatedAt` timestamps
- Add, view (details modal), edit, activate/deactivate, and permanently delete employees (with delete confirmation modal)
- Server-side search by employee name or email (`q`)
- Server-side filtering by department (`departmentId`) and active status (`active`)
- Department dropdown populated dynamically from the backend (`/api/departments`)
- Server-side pagination (`page`, `size`)
- Dashboard summary cards (total, active, inactive employees, and department count)
- Validation for required fields, email format, non-future joining date, and unique email addresses (returning structured field errors and conflict messages)
- Responsive desktop and mobile UI with loading, empty-state, success, and error feedback

### Optional Improvements Included
- **Sorting:** Clickable column headers and sort selector for `name`, `jobTitle`, and `joiningDate` (ascending/descending)
- **CSV Export:** Export the currently filtered/sorted employee list via `GET /api/employees/export`
- **Automated Tests:** Integration tests in `EmployeeControllerIntegrationTest.java` covering migrations, CRUD, validation errors, duplicate email conflicts, search/filter/sort/pagination, and CSV export

## Prerequisites
1. **JDK 17** or later
2. **MySQL Server 8** or later (for default MySQL mode)
3. **Spring Tool Suite (STS)** or any terminal (Maven Wrapper `mvnw` / `mvnw.cmd` is included—no global `mvn` required)

## Database Setup & Migrations
The project provides **both** repeatable Flyway migrations and a standalone SQL script:

1. **Automatic Migrations (Flyway):**
   - `src/main/resources/db/migration/V1__create_schema.sql` creates `departments` and `employees` tables with foreign-key and unique constraints and indexes.
   - `src/main/resources/db/migration/V2__seed_data.sql` seeds 6 departments and 12 sample employees idempotently.
   - `spring.jpa.hibernate.ddl-auto=validate` verifies the JPA entities match the migrated schema on startup.
2. **Manual MySQL Script (optional):**
   - You can also execute `database/employee_directory.sql` directly in MySQL Workbench or the MySQL CLI to create the `employee_directory` database, tables, and sample records.
   - Because `spring.flyway.baseline-on-migrate=true` and `baseline-version=0` are enabled, Flyway works cleanly even if you ran `database/employee_directory.sql` first.

### Environment Configuration
Default settings in `src/main/resources/application.properties` use environment variables so no credentials are stored in Git:
- `DB_URL` (default: `jdbc:mysql://localhost:3306/employee_directory?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: blank)

Example (Windows PowerShell):
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:DB_URL="jdbc:mysql://localhost:3306/employee_directory?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
```

## How to Run
### Option 1: Spring Tool Suite (STS) / Eclipse
1. Open STS → **File → Import → Maven → Existing Maven Projects**.
2. Select the `EmployeeDirectory_OS3` folder (`pom.xml`) and finish.
3. Ensure MySQL Server (`MySQL80`) is running (and set `DB_PASSWORD` in Run Configurations → Environment if your MySQL `root` user has a password).
4. Right-click `EmployeeDirectoryApplication.java` → **Run As → Spring Boot App**.
5. Open `http://localhost:8080` in your browser.

### Option 2: Terminal (with MySQL)
```powershell
.\mvnw.cmd spring-boot:run
```
(On macOS/Linux: `./mvnw spring-boot:run`)

### Option 3: Quick Local Demo Profile (Persistent H2 in MySQL Mode)
If MySQL is not started yet, you can run with the `h2` profile, which persists data locally under `./data/employee_directory`:
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```
Then open `http://localhost:8080`.

## Running Automated Tests
```powershell
.\mvnw.cmd test
```

## Data Model
- **Department (`departments`)**: `id`, `department_name` (unique), `description`
- **Employee (`employees`)**: `id`, `name`, `email` (unique), `job_title`, `department_id` (FK → `departments.id`), `joining_date`, `active_status`, `created_at`, `updated_at`
- Relationship: **One Department → Many Employees** (`@ManyToOne` on `Employee.department`).

## REST API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/employees` | List employees (`q`, `departmentId`, `active`, `page`, `size`, `sortBy`, `direction`) |
| `GET` | `/api/employees/export` | Export filtered/sorted employees as CSV |
| `GET` | `/api/employees/{id}` | Get single employee details |
| `POST` | `/api/employees` | Create a new employee (validates fields & unique email) |
| `PUT` | `/api/employees/{id}` | Update an existing employee |
| `PATCH` | `/api/employees/{id}/status` | Activate or deactivate an employee (`{"activeStatus": true/false}`) |
| `DELETE` | `/api/employees/{id}` | Permanently delete an employee |
| `GET` | `/api/departments` | List all departments sorted by name |
| `GET` | `/api/departments/{id}` | Get department by ID |
| `GET` | `/api/dashboard` | Summary counts (`totalEmployees`, `activeEmployees`, `inactiveEmployees`, `totalDepartments`) |

### Create / Update JSON Example
```json
{
  "name": "Ganesh Mate",
  "email": "ganesh.mate@example.com",
  "jobTitle": "Java Developer",
  "departmentId": 2,
  "joiningDate": "2025-07-01",
  "activeStatus": true
}
```

## Screenshots
1. **Dashboard & Employee Directory**
   ![Dashboard and Employee List](screenshots/01-dashboard-employee-list.png)
2. **Add Employee Form & Validation**
   ![Add Employee Validation](screenshots/02-add-employee-validation.png)
3. **Employee Details Modal**
   ![Employee Details Modal](screenshots/03-employee-details.png)
4. **Search, Department/Status Filters & Sorting**
   ![Search and Filters](screenshots/04-search-and-filters.png)
5. **Edit Employee & Status Management**
   ![Edit Employee and Status](screenshots/05-edit-and-status.png)

## Architecture & Review Notes
- **Frontend → Backend Communication:** `static/js/app.js` calls the Spring Boot REST endpoints (`/api/employees`, `/api/departments`, `/api/dashboard`) using `fetch` with JSON payloads and query parameters for search, filter, sorting, and pagination.
- **Data Storage & Validation:** `Employee` has a `@ManyToOne` relationship to `Department` (`employees.department_id → departments.id`). Inputs are validated client-side and server-side with Jakarta Bean Validation (`@Valid`) and `EmployeeService` unique-email checks; `GlobalExceptionHandler` returns structured `400`, `404`, and `409` JSON error payloads.
- **Database Repeatability:** Flyway (`V1__create_schema.sql`, `V2__seed_data.sql`) and `database/employee_directory.sql` provide repeatable schema setup and sample data without storing credentials in the repository.
