# Learning guide

Start with the [setup instructions](README.md). Keep the source open beside this guide. Add one employee, write down the ID, then follow that ID through each menu choice.

## A short interview introduction

“I built a console directory in Java 17. The menu validates input and passes employee objects to a class that runs SQL through JDBC. MySQL assigns each ID and enforces unique email addresses. I tested it against a real MySQL server, including duplicate emails and searches after deletion.”

Practice explaining the next example in your own words before memorizing any terminology.

## Trace one employee from keyboard to disk

1. Maven compiles the Java files and starts `Main.main` with Connector/J on the classpath. The classpath tells Java where to find classes and libraries.
2. `Database.connect()` reads configuration. JDBC is Java's API for relational databases. Connector/J is the driver that implements that API for MySQL. The driver registers automatically when available on the classpath.
3. `DriverManager.getConnection` uses the URL, username and password to open a MySQL session. In `jdbc:mysql://localhost:3306/employee_management`, mysql selects the driver, localhost names this machine, 3306 is the port and employee_management is the database.
4. Main passes that connection to the EmployeeDao constructor. It passes the resulting DAO and a Scanner to the Main constructor. The DAO is simply the object responsible for database access.
5. Enter `1`. The switch calls `readEmployee(0)`. Enter Tara Sen, tara@example.com, QA and 31000.25. Each prompt accepts a complete line. A failed check repeats the relevant prompt.
6. The constructor creates an Employee in memory. ID 0 is a temporary convention. The INSERT lists only name, email, department and salary.
7. `add` prepares a statement. `bindDetails` places Tara's values in positions 1 through 4. `executeUpdate()` sends the write. MySQL checks constraints, allocates an ID and saves the row under JDBC's default auto-commit behavior.
8. `getGeneratedKeys()` returns a result set. Moving to its first row and reading column 1 gives the ID. The menu prints it. In the recorded run this was 4.
9. Enter `3` and that ID. `findById` binds the ID, executes a SELECT and calls `mapRow`. This creates a **new** Employee from stored values. Main prints it. The original object still has ID 0.
10. Enter `4` and the ID. Main first checks that the employee exists. Enter all four fields again, changing QA to Engineering and salary to 33000. UPDATE binds the ID last to choose which row changes.
11. Enter `6` and Engineering. The DAO builds a list by walking the matching rows. Choice `2` uses the same loop without a department restriction.
12. Enter `5`, the ID and yes. DELETE returns a count of one. Searching again returns an empty Optional and the menu reports the missing employee.
13. Enter `0`. Returning from run ends the resource block and closes the connection and scanner. Earlier committed changes survive closing the application.

## Read the Java files

All four application files share the package `com.example.employees`. A package groups related classes. Maven expects this package under `src/main/java/com/example/employees`. Test code follows the same path inside `src/test/java`.

### [Employee.java](src/main/java/com/example/employees/Employee.java) · the data

A class describes the data each object holds. Two employees are two instances of this class with independent values.

- `Employee(id, name, email, department, salary)` is the constructor. In `this.name = name`, the left side is the object's field and the right side is the argument.
- `getId()` returns the integer primary key. `getName()` returns the display name. `getEmail()` returns the unique contact address. `getDepartment()` returns the department text. `getSalary()` returns a BigDecimal.
- Encapsulation means the class controls access to its fields. Here private blocks direct access and final permits assignment only during initialization. There are no setters. To edit data we construct a replacement with the same ID. This keeps a previously read object stable.
- BigDecimal constructed from the input string represents decimal amounts exactly. MySQL DECIMAL stores the same kind of value. Binary floating point can introduce rounding surprises with amounts such as 0.10.

### [Database.java](src/main/java/com/example/employees/Database.java) · opening a session

- `connect()` is static, so Main calls it without creating a Database object. It uses the local URL if EMS_DB_URL is absent or blank. It supplies credentials separately to DriverManager.
- `required(key)` looks up one environment variable and throws IllegalStateException if it is missing or blank. This gives the user a configuration message before attempting login.

The app keeps one connection for one interactive user. A server with many simultaneous requests would need a different connection strategy. Here a connection pool would add extra setup without helping the single menu loop.

### [Main.java](src/main/java/com/example/employees/Main.java) · the conversation

| Method | What to watch for |
| --- | --- |
| `Main(dao, input)` | Saves the DAO and scanner. A test can pass a scanner reading text instead of a keyboard. |
| `main(args)` | Static entry point. Opens resources, builds the objects, calls run and handles startup or input termination. |
| `run()` | Repeats the switch. Arrow cases avoid fall-through. Choice 0 returns. Search uses ifPresentOrElse to handle a found or missing row. |
| `update()` | Checks the ID first to avoid asking for four fields for a missing employee. Also checks the final row count in case the employee disappeared. |
| `delete()` | Accepts only a case-insensitive yes as confirmation. Reports cancellation, deletion or a missing ID. |
| `readEmployee(id)` | Collects fields and checks a basic email pattern. The pattern requires text before @ and a domain containing a dot. It cannot verify mailbox ownership. |
| `read(label)` | Prints the prompt and strips surrounding whitespace. Using nextLine everywhere avoids leftover newline problems when switching from numbers to text. |
| `readText(label, limit)` | Repeats until text is nonblank and within the field's length limit. |
| `readId()` | Parses a Java int, catches invalid or oversized input and requires a value above zero. |
| `readSalary()` | Allows 1–10 whole digits and an optional point with 1–2 fractional digits. signum checks positivity. No commas or exponential notation. |
| `display(employees)` | Prints a message for an empty list or calls printEmployee for each object. |
| `printEmployee(employee)` | Uses printf to display the ID, three text fields and salary to two decimal places. |

`this::printEmployee` means “use this object's printEmployee method for each supplied employee.” The empty argument lambda `() -> ...` in the search branch runs when there is no employee.

### [EmployeeDao.java](src/main/java/com/example/employees/EmployeeDao.java) · the SQL boundary

| Method | SQL or responsibility | Result |
| --- | --- | --- |
| `EmployeeDao(connection)` | Keeps the connection supplied by Main | One DAO tied to that session |
| `add(employee)` | `INSERT INTO employees (name, email, department, salary) VALUES (?, ?, ?, ?)` | Generated integer ID |
| `findAll()` | `SELECT id, name, email, department, salary FROM employees ORDER BY id` | List sorted by ID, possibly empty |
| `findById(id)` | Same five columns with `FROM employees WHERE id = ?` | Optional containing zero or one Employee |
| `findByDepartment(department)` | Same columns with `FROM employees WHERE department = ? ORDER BY id` | All matching employees in ID order |
| `update(employee)` | `UPDATE employees SET name = ?, email = ?, department = ?, salary = ? WHERE id = ?` | Whether one row matched with default Connector/J settings |
| `delete(id)` | `DELETE FROM employees WHERE id = ?` | Whether one row was removed |
| `bindDetails(statement, employee)` | Calls setString three times and setBigDecimal once | Fills the first four parameters of INSERT and UPDATE |
| `readEmployees(statement)` | Executes the prepared SELECT and loops over rows | An ArrayList of Employee objects |
| `mapRow(rows)` | Reads the current row by column name with getInt, getString and getBigDecimal | One new Employee |

The WHERE clause limits an update or delete to its intended ID. A primary key is unique, so that condition can match at most one row. ORDER BY makes list order predictable. Equality on department matches the full value according to the table's collation.

#### Why a prepared statement matters

```java
String sql = "DELETE FROM employees WHERE id = ?";
try (PreparedStatement statement = connection.prepareStatement(sql)) {
    statement.setInt(1, id);
    return statement.executeUpdate() == 1;
}
```

The SQL structure is fixed. JDBC parameters count from 1. A typed setter supplies data for each placeholder. With a string parameter, an apostrophe in O'Neil remains part of the name. The filter test supplies `HR' OR '1'='1` as one department value. It matches no rows. Concatenating input into the SQL text could let input change the condition. Validation and parameter binding serve different purposes.

A ResultSet starts before the first row. Call next() before reading fields. Use if for a unique ID and while for many rows. executeQuery returns rows. executeUpdate returns a count. To retrieve a new ID, the INSERT also requests RETURN_GENERATED_KEYS. Reading the largest ID instead would risk returning another user's insert.

## Understand the SQL scripts

[Schema](sql/schema.sql) creates a database if missing, then USE selects it for the rest of that client session. CREATE TABLE IF NOT EXISTS preserves an existing table. It will not upgrade an older definition.

| Column or setting | Reason |
| --- | --- |
| id INT AUTO_INCREMENT PRIMARY KEY | MySQL assigns an indexed unique identifier. Deleted IDs can leave gaps. |
| name VARCHAR(100) NOT NULL | Names may repeat. The console rejects blanks because NOT NULL alone permits empty strings. |
| email VARCHAR(150) NOT NULL UNIQUE | The database rejects duplicates even if two users submit at once. |
| department VARCHAR(60) NOT NULL | Simple text keeps the example to one table. Spelling variants are a limitation. |
| salary DECIMAL(12,2) NOT NULL CHECK (salary > 0) | Twelve total digits, two after the point and ten before it. The check protects against nonpositive direct inserts. |
| utf8mb4 and utf8mb4_0900_ai_ci | Unicode storage with accent- and case-insensitive comparisons, including email uniqueness and department filtering. |

[Sample data](sql/sample.sql) selects the database and inserts three fictional employees in one INSERT. Each tuple follows the listed column order. MySQL fills in id. The README's SELECT * verification query requests every column ordered by ID. Application queries list columns explicitly to make their dependencies clear.

## Follow an error

- Typing abc as an ID causes NumberFormatException. The local catch prints the retry prompt and the loop reads another line. No query has run yet.
- A second copy of an email reaches MySQL. Its unique constraint raises SQL error 1062. DAO methods declare `throws SQLException`, so control returns to the catch inside run, which displays a friendly message and repeats the menu.
- A connection error with SQLState beginning 08 ends the loop. A startup SQLException is handled by main. Other operation errors display a numeric code to help troubleshooting without printing raw database details.
- When input ends unexpectedly, Scanner throws NoSuchElementException. Main prints a goodbye message.
- Try-with-resources closes each ResultSet and PreparedStatement even on errors. The DAO leaves the shared connection open for the next operation. Main owns it and closes it on exit.

## [EmployeeDaoTest.java](src/test/java/com/example/employees/EmployeeDaoTest.java) · proving behavior

JUnit runs this class only when EMS_RUN_TESTS equals true. Its tests use the actual driver and MySQL. The Maven compiler targets Java 17, Surefire runs JUnit, and the exec plugin starts Main. The test-scoped JUnit dependency is only needed during testing.

- `setUp()` runs before each test. SHOW CREATE TABLE employees returns the table name and definition. The test reads column 2, changes CREATE TABLE to CREATE TEMPORARY TABLE and resets the starting ID to 1 if a counter is present. The temporary table has the same name and hides the original on this connection. Its rows start empty. This setup uses Statement for database-generated structure and fixed metadata SQL. No menu input enters those statements.
- `close()` runs after each test. Closing that session discards the temporary table.
- `sample()` builds reusable O'Neil data with a decimal salary.
- `addAndSearch()` verifies the generated ID and reads every saved field back.
- `listAndFilter()` checks an empty list, inserts two employees, checks order, then tries lowercase hr and a SQL-like string.
- `updateDetails()` edits four fields and fetches the row again to verify them.
- `deleteAndCheckMissingId()` deletes once, searches and checks that another delete and update fail cleanly.
- `duplicateEmail()` expects SQLException code 1062 and verifies that one row remains.
- `validateConsoleInput()` supplies scripted answers, including invalid fields and a cancelled delete, and checks what was saved.

Read [the actual results](TEST_RESULTS.md). To practice debugging, place a breakpoint in bindDetails and compare the parameter positions for Add and Update.

## 30 interview questions and answers

These are practice questions based on this project for a fresher interview. Try answering each before reading the explanation.

1. **What problem does your application solve?** It lets a console user maintain a persistent directory, find an employee by ID and see everyone in a department.
2. **What does CRUD mean here?** Create is add, read includes list, search and filter, update replaces four fields, and delete removes a row.
3. **Why use Java 17?** It supports the arrow switch used by the menu and provides JDBC, Scanner and BigDecimal through the standard library.
4. **What is a class versus an object?** Employee is the class. Asha and Kabir are separate objects created from it, each holding its own field values.
5. **What does the constructor do?** It receives the initial field values when new Employee is called. The DAO constructor instead receives a connection it needs to run queries.
6. **Where is encapsulation used?** Employee fields are private and final. The menu can read them through getters and creates a new object when editing.
7. **Which OOP features did you actually use?** Classes, objects, constructors and encapsulation organize the app. Calling a JDBC interface such as Connection lets the MySQL driver supply the implementation. There is no custom inheritance hierarchy.
8. **Why put SQL in a DAO?** When changing the SELECT order I can edit EmployeeDao without rewriting the menu or input prompts.
9. **What is JDBC?** It is a Java API for connecting to databases, binding parameters, executing statements and reading results. This project uses java.sql interfaces.
10. **What does Connector/J provide?** It implements those interfaces for MySQL and communicates with the server. Maven places the driver on the runtime classpath.
11. **How does the application connect?** Database.connect reads environment variables and passes the URL and credentials to DriverManager.getConnection. Main shares the returned session with the DAO.
12. **Why keep credentials in environment variables?** A developer can configure the login without editing tracked files. Environment variables still need care because child processes can inherit them.
13. **Why use PreparedStatement?** It separates the SQL structure from values. An apostrophe in a name stays inside the value and cannot close a SQL literal supplied by the programmer.
14. **Why is the ID parameter numbered five in update?** The first four placeholders are name, email, department and salary. JDBC starts numbering at one and the WHERE clause comes last.
15. **When do you use executeQuery versus executeUpdate?** SELECT returns a ResultSet through executeQuery. INSERT, UPDATE and DELETE use executeUpdate to report a row count.
16. **Why call next on a ResultSet?** The cursor starts before the first row. next moves to a row if one exists and returns false when there are no more.
17. **How do you retrieve an assigned ID?** Request generated keys when preparing the INSERT, execute it, then read the first column of the generated keys result.
18. **Why have both a primary key and a unique email?** The ID gives a stable identity for edits. The unique email prevents duplicate contact addresses while allowing an address to change.
19. **Why use Optional for a search?** A primary key can return at most one employee. Optional.empty explicitly represents the missing case so Main can display a message.
20. **Why return a List for department filtering?** Many employees may belong to one department. The DAO keeps the SQL result order in an ArrayList and returns an empty list for no matches.
21. **How is salary precision preserved?** The console validates the number of digits, builds BigDecimal from text and calls setBigDecimal. MySQL stores DECIMAL(12,2).
22. **What happens if someone enters a negative ID or a very large integer?** Negative values fail the positivity check. An integer outside the Java int range triggers NumberFormatException. Both lead to another prompt.
23. **What is a checked exception in this code?** SQLException is checked. A method must catch it or declare it with throws. NumberFormatException is unchecked, but the menu catches it so the user can retry.
24. **Why use try-with-resources?** It closes JDBC resources even if a query fails or a method returns early. This prevents statements and result sets from accumulating.
25. **What happens if two employees use the same email?** MySQL rejects the second write with code 1062. The menu reports the conflict. The duplicateEmail test confirms one stored row.
26. **How do you prevent an accidental mass delete?** DELETE includes WHERE id = ? with a primary key. The menu also requires a positive ID and an explicit yes.
27. **When would you use a transaction?** Current writes each use one auto-committed statement. If a salary change and an audit entry had to succeed together, I would disable auto-commit, perform both, commit on success and roll back on failure.
28. **How could you improve performance for a large directory?** Measure the department query with EXPLAIN, consider an index on department, and return pages of results instead of loading all rows at once.
29. **How did you prove that updates and deletes worked?** I fetched the updated record and compared its fields. After deletion I searched again and checked that a second delete affected no row. The console run also confirmed these outcomes.
30. **How would you add a phone number?** Add a VARCHAR column through a migration, update the model and constructor, prompt for the value, adjust every SELECT, INSERT, UPDATE, parameter position and row mapping, print the field and extend the tests. Text preserves leading zeros and a country prefix.

## Practice making a change

Add a menu choice to show employees earning at least a given salary. Reuse readSalary, introduce a DAO method using `WHERE salary >= ? ORDER BY id`, bind with setBigDecimal and reuse readEmployees and display. With only the three samples, a threshold of 50000 should return Asha and Mira. Test equality, a threshold above all salaries and a decimal threshold. Explain why using greater-than alone would omit Asha.
