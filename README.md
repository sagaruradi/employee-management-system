# Employee Management System

A Java 17 console app for maintaining a small employee directory in MySQL. It uses plain JDBC so you can trace each menu choice to the SQL it executes.

## What you can do

| Choice | Action | Example |
| --- | --- | --- |
| 1 | Add an employee and see the generated ID | Tara Sen, tara@example.com, QA, 31000.25 |
| 2 | List employees in ID order | Check which IDs exist |
| 3 | Look up one employee | Enter the ID returned by Add |
| 4 | Replace name, email, department and salary | Move Tara to Engineering and enter 33000 |
| 5 | Delete by ID | Type `yes` to confirm, anything else to cancel |
| 6 | Filter by department | `engineering` matches `Engineering` |
| 0 | Exit | Closes the connection |

The console checks text lengths, basic email format, positive IDs and salary precision. MySQL enforces unique emails. JDBC prepared statements bind employee input as values.

## Run locally

Use a **JDK 17**, **Maven 3.9**, **MySQL Server 8.0.16+ or 8.4** with the MySQL client, and **Git**. MySQL Workbench can run the SQL scripts if you prefer a graphical editor. Start the server first. Run commands from the folder containing `pom.xml`.

```sh
java -version
mvn -version
mysql --version
git --version
```

Check that Maven reports Java 17. If needed, set `JAVA_HOME` to your JDK folder and add the JDK and Maven `bin` folders to PATH.

### 1. Create the schema and load examples

Sign in with a MySQL account that can create databases. Replace `admin_name` with your own account. The client prompts for its password.

```sh
mysql -u admin_name -p
```

At the MySQL prompt run the following. Load the optional sample file once per empty table. Running it twice causes a duplicate email error.

```sql
SOURCE sql/schema.sql
SOURCE sql/sample.sql
SELECT * FROM employee_management.employees ORDER BY id;
exit
```

For everyday use, choose a local MySQL account with SELECT, INSERT, UPDATE and DELETE on `employee_management.employees`. Tests also need CREATE TEMPORARY TABLES on the database. An administrator can assign these privileges in Workbench. Keep passwords out of source files, JDBC URLs, screenshots and Git.

### 2. Configure the current terminal

Windows PowerShell 5.1 or PowerShell 7

```powershell
$env:EMS_DB_USER = Read-Host 'MySQL username'
$env:EMS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'MySQL password' -AsSecureString)).Password
```

Bash on Linux or macOS

```bash
read -rp "MySQL username: " EMS_DB_USER
read -rsp "MySQL password: " EMS_DB_PASSWORD
echo
export EMS_DB_USER EMS_DB_PASSWORD
```

The default JDBC URL is `jdbc:mysql://localhost:3306/employee_management`. Set `EMS_DB_URL` if your host, port or database differs. Environment variables are inherited by child processes. Close this terminal after use. The app does not read a .env file.

### 3. Start the menu

```sh
mvn -q compile exec:java
```

Example session with the sample data and a fresh ID sequence

```text
Choice> 1
Name> Tara Sen
Email> tara@example.com
Department> QA
Salary> 31000.25
Added employee #4

Choice> 3
Employee ID> 4
#4 | Tara Sen | tara@example.com | QA | 31000.25
```

Use the actual ID shown on your screen. Even a rejected duplicate email can leave a gap in the ID sequence. Enter salaries with a decimal point. The application assumes one consistent currency and pay period for all rows.

## Terminal walkthrough

The screenshots show separate menu sessions on the same MySQL database. Each session reads the changes saved by the previous one.

**List, add and search.** Choice 2 shows the three sample rows. Choice 1 adds Tara Sen and choice 3 retrieves her by the generated ID.

![Employee 4 added and found in QA with salary 31000.25](docs/screenshots/create-read.png)

**Update and filter.** Choice 4 moves Tara to Engineering. Choice 6 lists the three matching employees and shows her new salary.

![Engineering filter includes Tara with salary 33000.00](docs/screenshots/update-filter.png)

**Delete and verify.** After confirmation, another search for the same ID returns no employee.

![Deletion confirmed and a subsequent search reports employee not found](docs/screenshots/delete-search.png)

## How the pieces fit

```text
Keyboard → Main → EmployeeDao → JDBC / Connector-J → MySQL
             ↑         |
             └ Employee objects from query results
Database opens the connection used by EmployeeDao.
```

| File | Responsibility |
| --- | --- |
| [Main.java](src/main/java/com/example/employees/Main.java) | Menu, prompts, validation, output and error handling |
| [Employee.java](src/main/java/com/example/employees/Employee.java) | One employee's five fields and getters |
| [Database.java](src/main/java/com/example/employees/Database.java) | Environment settings and JDBC connection |
| [EmployeeDao.java](src/main/java/com/example/employees/EmployeeDao.java) | SQL, parameter binding and row mapping |
| [schema.sql](sql/schema.sql) and [sample.sql](sql/sample.sql) | Database structure and three example rows |
| [pom.xml](pom.xml) | Java release, MySQL driver, JUnit and Maven plugins |

## Verify the project

Database tests are opt-in. With the schema and environment set above, run these commands in PowerShell.

```powershell
$env:EMS_RUN_TESTS = 'true'
mvn clean package
Remove-Item Env:EMS_RUN_TESTS
```

In Bash use `EMS_RUN_TESTS=true mvn clean package`. Without the flag all six database tests are **skipped**. Check the counts in Maven output or `target/surefire-reports`. Each test uses a fresh temporary copy of the table structure on its own MySQL connection. Use a development database.

The Maven summary below shows a run with database tests enabled. The terminal filters the build log to show the test counts and build status.

![Maven build successful with six tests and no failures, errors or skips](docs/screenshots/maven-tests.png)

See [test results](TEST_RESULTS.md) for the recorded run and [the learning guide](LEARNING_GUIDE.md) for a code walkthrough and 30 interview questions.

## Troubleshooting

- **Missing environment variable** — Run Maven in the same terminal where you supplied the credentials.
- **Connection failed** — Check the running server, port and database name. Code 1045 indicates a login or access problem. Code 1049 means the database is missing.
- **Code 1146** — Run the schema script against the database selected by the JDBC URL.
- **Email already in use** — Search the list for that email and update the existing record or choose a different address.

## Git and GitHub

Use `git status` and `git diff` to inspect changes. Stage only intended source, SQL and documentation files. Review `git diff --cached` before committing. Local tools, build output and environment files are ignored. When publishing to GitHub, use fictional examples and review the commit history for secrets first.
