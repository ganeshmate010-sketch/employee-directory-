# Employee Directory – OS3

A Java Spring Boot + MySQL full-stack Employee Directory application implementing **Assignment 2: Employee Directory** with Spring Web, Spring JDBC (`JdbcTemplate`), Bean Validation, Bootstrap 5, and JavaScript.

## Technology Stack
- **Backend:** Java 17+, Spring Boot 3.4.5, Spring Web (REST API), Spring JDBC (`JdbcTemplate`), Spring Validation
- **Database:** MySQL 8+ with repeatable SQL schema and sample seed setup (`schema.sql`, `data.sql`, `database/employee_directory.sql`)
- **Frontend:** HTML5, CSS3, Bootstrap 5, Vanilla JavaScript
- **Build Tool:** Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Implemented Features
- Employee fields: `name`, `email`, `jobTitle`, `departmentId`, `joiningDate`, `activeStatus`, plus `createdAt` and `updatedAt` timestamps
- Add, view (details modal), edit, activate/deactivate, and permanently delete employees (with delete confirmation modal)
- Server-side search by employee name or email (`q`)
- Server-side filtering by department (`departmentId`) and active status (`active`)
- Server-side pagination (`page`, `size`) and sorting (`name`, `jobTitle`, `joiningDate`)
- CSV export of the currently filtered/sorted employee list (`GET /api/employees/export`)
- Department selector populated dynamically from the backend (`GET /api/departments`)
- Dashboard summary cards (total, active, inactive employees, and department count)
- Client-side and server-side validation for required fields, email format, non-future joining date, and unique email addresses
- Responsive desktop and mobile UI with loading, empty-state, success, and error messages

## Prerequisites
1. **JDK 17** or later
2. **MySQL Server 8** or later
3. **Spring Tool Suite (STS)** or any terminal (Maven Wrapper `mvnw` / `mvnw.cmd` is included)

## Database Setup (Repeatable SQL Setup)
The project includes a repeatable SQL setup in two places:
1. **Automatic Startup Initialization:**
   - `src/main/resources/schema.sql` creates the `departments` and `employees` tables using `CREATE TABLE IF NOT EXISTS` with foreign key and unique constraints.
   - `src/main/resources/data.sql` seeds 6 departments and 12 sample employees using `INSERT IGNORE` so restarts never duplicate rows.
2. **Manual MySQL Workbench / CLI Script:**
   - You can also run `database/employee_directory.sql` in MySQL Workbench or the MySQL CLI to create the `employee_directory` database, tables, and sample data.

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

### Option 2: Terminal
```powershell
.\mvnw.cmd spring-boot:run
```
(On macOS/Linux: `./mvnw spring-boot:run`)

Then open `http://localhost:8080`.

## Data Model
- **Department (`departments`)**: `id`, `department_name` (unique), `description`
- **Employee (`employees`)**: `id`, `name`, `email` (unique), `job_title`, `department_id` (FK → `departments.id`), `joining_date`, `active_status`, `created_at`, `updated_at`
- Relationship: **One Department → Many Employees** (`employees.department_id` references `departments.id`).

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
- **Frontend → Backend Communication:** `static/js/app.js` calls the Spring Boot REST endpoints (`/api/employees`, `/api/employees/export`, `/api/departments`, `/api/dashboard`) using `fetch` with JSON payloads and query parameters.
- **Data Storage & Validation:** `EmployeeRepository` and `DepartmentRepository` use `JdbcTemplate` with parameterized SQL queries (`?` placeholders) and `RowMapper`. Inputs are validated client-side in `app.js` and server-side with Bean Validation (`@Valid`) plus `EmployeeService` unique-email checks; `GlobalExceptionHandler` returns structured `400`, `404`, and `409` JSON error payloads.
- **Database Repeatability:** `schema.sql`, `data.sql`, and `database/employee_directory.sql` use `CREATE TABLE IF NOT EXISTS` and `INSERT IGNORE` for repeatable schema setup and sample data without storing credentials in Git.
