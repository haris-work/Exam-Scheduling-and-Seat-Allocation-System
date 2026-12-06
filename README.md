# Exam Scheduling and Seat Allocation System

![Interface Screenshot](docs/interface.png)

This is a Java 17+ desktop application built with **Java Swing**. It provides examination CRUD, timetable generation, seat allocation, invigilator duty assignment, publication, student/invigilator views, local notifications, audit history, and CSV exports.

## 1. Project structure

```text
Exam-Scheduling-And-Seat-Allocation/
│
├── src/                         Java application source code
│   ├── app/                     Program entry point and dependency setup
│   ├── gui/                     Java Swing windows, screens, and shared visual theme
│   ├── model/                   Data objects used by the application
│   ├── services/                Business rules and operations
│   ├── security/                Demo login and user roles
│   └── storage/                 Reading and writing local data files
│
├── tests/                       Automated smoke test
├── data/                        Included demo database files; updated by the app
├── dist/                        Built runnable JAR
├── docs/                        Project report and explanation guides
│   ├── PROJECT_REPORT.pdf
│   ├── PROJECT_WALKTHROUGH.md
│   ├── GUI_DESIGN_GUIDE.md
│ 
│
├── build.bat                    Compiles source and creates the JAR
├── run.bat                      Builds then launches the application
├── test.bat                     Compiles and runs automated checks
└── .gitignore                   Excludes generated files from Git
```


## 2. What should you install on Windows?

Install **JDK 17 or newer (64-bit)**. Swing is included in the Java standard libraries, so there is no separate Swing installation.

After installation, open Command Prompt and check:

```bat
java -version
javac -version
```

Both commands should work. `java` runs the application; `javac` compiles the `.java` source files.

## 3. Run the application

1. Clone the project
2. Open the `Exam_Scheduling_Seat_Allocation_Project` folder.
3. Double-click `run.bat`.
4. `run.bat` calls `build.bat`, which compiles the source code and creates the JAR. It then launches that JAR.

You can also open Command Prompt in the project folder and run:

```bat
run.bat
```

To compile only, use `build.bat`. To run the already-built application directly, use:

```bat
java -jar dist\exam-scheduling-seat-allocation.jar
```


## 4. Demo login accounts

| Role | User ID | Password |
|---|---|---|
| Examination Officer | `officer` | `Exam@123` |
| Student | `S1001` (or another seeded student ID) | `Student@123` |
| Invigilator | `I-01` (or another seeded invigilator ID) | `Duty@123` |



## 5. Suggested application workflow

1. Sign in as the Examination Officer.
2. Open **Exam Records (CRUD)**. Select a row to load it for Update or Delete. Add, change, and remove a record to demonstrate all four CRUD operations.
3. Open **Plan & Reports**. Choose a future start date, a planning window (e.g. `10` days), and slots (e.g. `09:00,13:00`). Click **Generate Full Plan**.
4. Review the hall-wise seating and invigilator duty tables. Export both CSV reports if needed.
5. Click **Publish Schedule** after reviewing the generated plan.
6. Close the program and sign in as a student or invigilator to see the published schedule or assigned duties.
7. Sign back in as Officer to review the audit log and in-app notifications.

## 6. How the GUI connects to the Java application

There is no web server or separate front-end project. The GUI is also Java code and is built with Swing components.

- `app/ExamSchedulerApp.java` starts the program, loads data, creates service objects, opens `LoginDialog`, and then opens `MainFrame` after successful login.
- `gui/LoginDialog.java` is the styled sign-in window (`JDialog`). It calls `AuthenticationService` and creates a `UserSession`.
- `gui/MainFrame.java` is the main desktop window (`JFrame`). It builds the dashboard header, summary cards, navigation tabs, forms, buttons, and data tables. Button listeners call methods in `MainFrame`, and those methods call service classes.
- `gui/UiTheme.java` centralizes the navy/blue color palette and styling for cards, buttons, input fields, tabs, and tables. It changes presentation only; business rules remain in the service classes.
- `services/` contains the actual business rules. For example, the Generate button calls `PlanningService.generatePlan(...)`.
- `storage/DataStore.java` reads data when the application starts and saves changes to local `.db` files.


## 7. Graphical interface

The desktop interface uses a consistent navy, blue, white, and light-grey theme. The examination officer dashboard includes summary cards for exams, students, halls, and seat allocations. The login form keeps its Sign In and Exit buttons in a fixed footer so they remain visible on shorter screens. Exam and planning forms use compact label-above-field groups to leave more space for the records and report tables. Every main tab has a whole-page vertical scroll area for shorter screens; data tables also have their own scrollbars. The mouse wheel scrolls a table while it can move through rows and scrolls the complete page when the pointer is outside a table or the table reaches an edge. The window size adapts to the usable desktop area, and the tab strip can scroll horizontally on narrow displays. These are still Java Swing controls; no browser or web framework is used. `UiTheme.java` contains reusable styling, while `LoginDialog.java` and `MainFrame.java` create the screens.

## 8. Run the automated checks

Double-click `test.bat`, or run it from Command Prompt. A successful run ends with `ALL TESTS PASSED.` The test checks timetable generation, student clashes, seat capacity, hall and invigilator availability, publication, CRUD, invalid dates, report export, audit records, notifications, and demo logins.

## 9. Local files and exports

The application creates its `.db` files in `data/` the first time it runs. CSV exports are created in `exports/`. These generated files are excluded by `.gitignore` so demo data and generated output are not automatically added to Git.


