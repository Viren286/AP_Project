# University ERP (AP Project)

A desktop University ERP system in Java Swing, built for the Advanced Programming course. It has three roles (Admin, Instructor, Student) on top of two MySQL databases: `auth_db` for credentials and `erp` for academic data.

## Features

- **Login** with BCrypt-hashed passwords, failed-attempt tracking and account status (active, suspended, locked); admins can unlock accounts and approve or reject password-change requests
- **Admin:** manage admins, instructors, students and courses, switch on maintenance (read-only) mode, and back up or restore the database via `mysqldump`
- **Instructor:** define grading components (e.g. Midsem/Endsem with weights), view the roster, save scores, compute grades and view class stats
- **Student:** search and enroll in courses, drop courses before the deadline, see CGPA, and download a transcript or CSV

## Project layout

```
src/
  Constants/   enums (UserRole, DayOfWeek)
  CourseData/  Course, Component, Timings
  DAO/         database access (one DAO per table) + DatabaseConnection, Configuration
  Database/    schema.sql, db_seed.sql
  Factory/     UserFactory (creates users with hashed passwords)
  Frontend/    Main, AppController (Swing UI), ThemeSetup, background.png
  Service/     AuthService, CourseService, ExportService, DatabaseSeeder, ...
  Users/       User, Admin, Instructor, Student
```

## Setup

1. **MySQL 8:** create the databases and sample data:
   ```bash
   mysql -u root -p < src/Database/schema.sql
   mysql -u root -p < src/Database/db_seed.sql
   ```
2. **Config:** copy `db_config.properties.example` to `db_config.properties` in the folder you'll run the app from, and fill in your MySQL user and password.
3. **Libraries:** put these jars in a `lib/` folder:
   - [`mysql-connector-j`](https://mvnrepository.com/artifact/com.mysql/mysql-connector-j) (JDBC driver)
   - [`jbcrypt`](https://mvnrepository.com/artifact/org.mindrot/jbcrypt) 0.4 (password hashing)
   - [`opencsv`](https://mvnrepository.com/artifact/com.opencsv/opencsv) (CSV export; also needs `commons-lang3`)
4. **Build and run** (Java 17+). The quickest way is `./build.sh` (macOS/Linux) or `build.bat` (Windows), which check for the jars and config, compile, and start the app. To do it by hand:
   ```bash
   # macOS / Linux
   javac -d out -cp "lib/*" $(find src -name "*.java")
   cp src/Frontend/background.png out/
   java -cp "out:lib/*" Frontend.Main
   ```
   On Windows use `;` instead of `:` in the classpath, e.g. `java -cp "out;lib/*" Frontend.Main`.

## First login

On first launch, if there are no admins, `DatabaseSeeder` creates one:

- username `admin1`
- password `password`

Change it after logging in.
