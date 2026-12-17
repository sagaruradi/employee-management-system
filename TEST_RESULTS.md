# Test results

## Pre-publication review on 17 December 2026

On Windows, a clean export of commit `b335327` was built with Java 17, an empty Maven dependency cache and MySQL 8.4.8. Both SQL scripts ran through the MySQL client. The application and tests used an account with SELECT, INSERT, UPDATE, DELETE and CREATE TEMPORARY TABLES privileges on the review database.

With `EMS_RUN_TESTS=true`, `mvn -B -ntp clean package` completed in 34.202 seconds. All six tests ran with zero failures, errors or skips. The console reported a duplicate email and returned no matches for the SQL-like department input.

The duplicate insert consumed ID 4, so an initial scripted search for 4 missed the newly assigned ID 5. The [README walkthrough](README.md) uses a separate fresh database. The menu added and retrieved ID 4, updated the department and salary, filtered Engineering, deleted ID 4 and confirmed it was missing. The final count was three. The screenshots show live xterm.js sessions and a filtered view of the saved Maven log.

## Original development run

Run on 17 December 2026 on Windows with Corretto JDK 17.0.21, Maven 3.9.11, Connector/J 8.4.0 and a private MySQL Community Server 8.4.8 instance on 127.0.0.1 port 33761. Both SQL files were executed through the MySQL client. The server was shut down after testing.

## Console run

The Maven exec plugin ran the actual menu using scripted standard input. The following values came from the console output.

| Operation | Observed result |
| --- | --- |
| List | IDs 1, 2 and 3 were Asha Rao, Kabir Shah and Mira Das |
| Add | Tara Sen received ID 4 |
| Search | ID 4 returned tara@example.com, QA, 31000.25 |
| Update | The console reported Employee updated. |
| Filter | Engineering returned IDs 1, 3 and 4. Tara's row showed Engineering and 33000.00 |
| Delete | Confirming yes for ID 4 printed Employee deleted. |
| Search after delete | ID 4 printed Employee not found. |
| Independent count | MySQL returned 3 rows after the session |

A separate startup without credentials printed `Set the EMS_DB_USER environment variable.`

## Automated run

The first test setup failed because MySQL rejected an attempt to create a temporary table using LIKE with the same source and target name. The revised setup reads the table definition with SHOW CREATE TABLE and creates a session-local temporary table from it.

Final command with `EMS_RUN_TESTS=true` and database settings supplied via environment variables was `mvn -B -ntp clean package`.

```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Test | Verified |
| --- | --- |
| addAndSearch | Positive generated ID, apostrophe in O'Neil, all fields read back |
| listAndFilter | Empty list, ordered IDs, case-insensitive department match, SQL-like text returned no rows |
| updateDetails | All four edited values read back correctly |
| deleteAndCheckMissingId | Deleted row absent, repeated delete and missing update returned false |
| duplicateEmail | MySQL code 1062 and only one row remained |
| validateConsoleInput | Scripted invalid choices and fields followed by valid input and a cancelled delete left the expected record |

A separate MySQL count after the suite returned 3 permanent records. The full suite used the private server's administrator account. A separate launch with a limited CRUD account displayed all three sample employees and exited with choice 0. Remote servers and concurrent editors were not tested. See [README](README.md) to repeat the checks.
