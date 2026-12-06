# Project Walkthrough — How the Exam Scheduler Works

This guide explains the whole project before you study individual Java files.

## 1. What did we build?

The project is a **desktop application** for the examination office. It is written in Java and uses **Java Swing** for its graphical interface. It is not a website and it does not need a browser or a web server.

A user opens the program on Windows. A login dialog appears. After login, the main window changes according to the user's role:

- **Examination Officer:** can manage exam records, generate the timetable, view seating allocations and invigilator duties, publish the schedule, view resources, and inspect audit and notification records.
- **Student:** can view their own examination information after the officer publishes the schedule.
- **Invigilator:** can view their own assigned duties.


## 2. Read the folders as system layers

```text
src/
├── app/          Starts the application and connects its parts
├── gui/          What the user sees: windows, forms, buttons, tables, shared theme
├── model/        The data types: Exam, Student, Hall, Course, etc.
├── services/     The rules: CRUD, scheduling, seat assignment, reports
├── security/     Roles, login checking, and the signed-in session
└── storage/      Loading and saving the local data files

tests/            Automated checks of the application logic
```

The folders are separated by responsibility. This is the main example of the **Single Responsibility Principle (SRP)** in the project.

### What each layer should and should not do

| Layer | Main job | Example | It should not be responsible for |
|---|---|---|---|
| `app` | Start and connect components | `ExamSchedulerApp` | Building every form control or implementing scheduling rules |
| `gui` | Display information and receive user actions | `MainFrame`, `LoginDialog` | Deciding the timetable algorithm itself |
| `model` | Represent information | `Exam`, `Student`, `Hall` | Opening windows or writing files |
| `services` | Apply application/business rules | `PlanningService`, `ExamService` | Building Swing layouts |
| `security` | Check demo credentials and represent roles | `AuthenticationService` | Generating exams or seats |
| `storage` | Read/write local records | `DataStore` | Deciding if an exam time clashes |

## 3. The complete application startup flow

When you double-click `run.bat`, this happens:

1. **`run.bat`** changes the current directory to the project folder.
2. It calls **`build.bat`**.
3. **`build.bat`** finds every `.java` file under `src/` and sends the file list to `javac`.
4. `javac` compiles the source files into `.class` files in the `build/` folder.
5. The `jar` command packages those compiled classes into `dist/exam-scheduling-seat-allocation.jar` and records `app.ExamSchedulerApp` as the main class.
6. `run.bat` executes the JAR using `java -jar ...`.
7. Java calls `main()` in `app.ExamSchedulerApp`.

The Java startup class then:

1. Calls `UiTheme.install()` to select Nimbus when available and load the application's shared Swing theme defaults.
2. Creates a `DataStore` object and loads existing data from `data/`.
3. Creates service objects such as `ExamService`, `PlanningService`, and `CsvReportService`.
4. Schedules the graphical interface to open using `SwingUtilities.invokeLater(...)`.
5. Opens `LoginDialog`.
6. If authentication succeeds, opens `MainFrame` with the loaded data, service objects, and signed-in session.

**Important:** `run.bat` is a Windows launcher/build helper. It is not the GUI. `ExamSchedulerApp.java` is the Java entry point. `MainFrame.java` and `LoginDialog.java` contain the Swing GUI.

## 4. How Java Swing is integrated with the application

There is no separate GUI language or separate front-end program. The GUI is constructed by Java code using Swing classes.

### The two GUI files

**`src/gui/LoginDialog.java`**

- Extends `JDialog`, which is a dialog window.
- Creates a styled role drop-down (`JComboBox`), user-ID field (`JTextField`), password field (`JPasswordField`), message label (`JLabel`), and buttons (`JButton`).
- Places Exit and Sign In in a fixed footer at the bottom of the window so the buttons remain visible on shorter displays.
- Uses a role-cell renderer to keep the Examination Officer, Student, and Invigilator options aligned and readable.
- The Sign In button has an `ActionListener`. When clicked, Swing calls the `signIn()` method.
- `signIn()` calls `AuthenticationService.authenticate(...)`.
- On success, it stores a `UserSession` and closes the dialog.

**`src/gui/MainFrame.java`**

- Extends `JFrame`, which is the main application window.
- Creates a navy title banner and officer summary cards, then builds the role-specific tabs and screen layouts with `JPanel`, `JTabbedPane`, `BorderLayout`, `GridBagLayout`, and other Swing components.
- Uses `JTable` with `DefaultTableModel` to show exams, seats, duties, resources, audit entries, and notifications.
- Wraps each tab in a page-level `JScrollPane` and each table in its own row-level `JScrollPane`, so content and long tables remain reachable on smaller displays.
- Uses compact label-above-input groups for exam and plan forms to make more room for the tables.
- Uses text fields and combo boxes to collect user input.
- Buttons have `ActionListener` callbacks. Those callbacks call methods such as `createExam()`, `generatePlan()`, and `publishPlan()`.
- Those methods call service objects. The service objects perform the real work and update/save the data.
- After a successful operation, `refreshAll()` repopulates the tables and summary cards so the user sees the updated data.

**`src/gui/UiTheme.java`**

- Centralizes the navy, blue, green, red, white, and light-grey colors.
- Selects Nimbus when available and sets Swing look-and-feel defaults before any window is created.
- Provides helper methods to create white content cards, the navy banner, styled buttons, text fields, combo boxes, data tables, and navigation tabs.
- It changes only the visual presentation. It does not contain CRUD validation, timetable generation, or file storage.

### GUI-to-service connection example: Generate Full Plan

```text
Officer clicks "Generate Full Plan"
             │
             ▼
Swing ActionListener in MainFrame
             │
             ▼
MainFrame.generatePlan()
             │ reads the date/window/time-slot text fields
             ▼
PlanningService.generatePlan(...)
             │ validates constraints and creates a plan
             ▼
AppData is updated in memory
             │
             ├── NotificationService records messages
             ├── AuditService records the action
             └── DataStore.save(data) writes local files
             │
             ▼
MainFrame.refreshAll()
             │
             ▼
JTable models are updated; the officer sees the plan
```

That is the integration: Swing captures the click and input, the GUI calls Java service objects, and the service objects process data. `UiTheme` supplies reusable visual styling but is not part of the scheduling workflow. The components are connected through Java objects and method calls—not through HTTP, a browser, or a separate server.

## 5. The most important workflow: Create a timetable

`PlanningService` is the main scheduling engine. In simple terms it does the following:

1. Reads the requested start date, number of days, and time slots.
2. Validates the date, planning-window size, and time format.
3. Checks that exams, halls, and invigilators exist.
4. Groups students by course so it can find which students are enrolled in each exam.
5. Sorts exams so courses with more students are considered first.
6. For each exam, tries each date and time slot.
7. Rejects a slot when an enrolled student already has an overlapping exam.
8. Finds halls that are not occupied during that period.
9. Finds invigilators who are not already assigned during that period.
10. Calls `HallSelectionStrategy` to choose halls whose combined capacity is enough.
11. Assigns a hall and an invigilator, then numbers seats starting from 1 in each selected hall.
12. If an exam cannot be placed, it stops and reports the reason instead of silently creating an invalid plan.
13. Stores the completed schedule, seat allocations, and invigilator duties.
14. Notifies affected users, writes an audit entry, and saves the data.
15. Leaves the plan unpublished until the officer chooses **Publish Schedule**.

This is a **greedy heuristic**: it chooses a valid available slot as it processes the exams. It is not a mathematical optimizer and does not promise the best possible timetable for every dataset. The code checks the constraints it models, but a bigger real university system would need more advanced planning and database design.

## 6. How the four CRUD operations work

The main CRUD entity is `Exam`.

- **Create:** Officer fills the course, date, time, and duration fields, then clicks **Add Exam**. `MainFrame.createExam()` reads the fields and calls `ExamService.create(...)`.
- **Read:** The exam table is populated by `refreshExamRecords()`. Selecting a row also loads that exam into the form.
- **Update:** The officer selects a row and changes fields. `MainFrame.updateExam()` calls `ExamService.update(...)` using the selected exam ID.
- **Delete:** The officer selects a row and confirms. `MainFrame.deleteExam()` calls `ExamService.delete(...)`.

`ExamService` validates the input, updates `AppData`, clears any old generated seat/duty plan that is no longer valid, records audit/notification information, and asks `DataStore` to save.

## 7. Important Java concepts used in this project

| Java concept | Meaning in simple words | Example in this project |
|---|---|---|
| Class | A blueprint containing data and methods | `MainFrame`, `ExamService` |
| Object | A created instance of a class | `new ExamService(...)` |
| Field | A variable stored inside an object | `private final AppData data;` |
| Constructor | Runs when an object is created | `public MainFrame(...)` |
| Method | A named operation | `generatePlan(...)` |
| Record | A compact immutable data carrier | `record Course(String code, String name)` |
| Enum | A fixed set of named values | `UserRole` |
| Interface | A contract that implementing classes follow | `HallSelectionStrategy` |
| `implements` | Says a class follows an interface contract | `LargestFirstHallSelectionStrategy implements HallSelectionStrategy` |
| `extends` | Inherits from a parent class | `MainFrame extends JFrame` |
| `private` | Accessible only inside that class | Private helper methods |
| `public` | Accessible from other classes | Service methods called by the GUI |
| `final` | A variable reference cannot be reassigned | Service fields in `MainFrame` |
| `List` | Ordered collection of items | `data.exams` |
| `Map` | Key/value lookup structure | Map exam IDs to `Exam` objects |
| `Set` | Collection of unique items | Unique IDs in notification logic |
| Lambda `e -> ...` | Small function passed as a value | Button listeners and stream filters |
| Stream | Operations over a collection | Filtering and sorting students/exams |
| Exception | Signals an operation could not complete normally | Invalid date or student clash |
| `LocalDate` | Date without a time | Exam date |
| `LocalTime` | Time without a date | Exam start time |
| `ActionListener` | Code that runs after a Swing action | Button click event |
| `JTable` | Swing table component | Exam and seating tables |
| `DefaultTableModel` | Holds rows/columns displayed by a `JTable` | `examModel`, `seatingModel` |

## 8. How the two selected design principles appear in the code

### Single Responsibility Principle (SRP)

Examples:

- `MainFrame` displays screens and forwards user actions.
- `ExamService` handles exam CRUD and its validation.
- `PlanningService` generates schedules, seats, and duties.
- `DataStore` only handles persistence.
- `AuditService` only records audit events.
- `NotificationService` only creates in-app notifications.
- `CsvReportService` only exports CSV reports.

This separation means a change to CSV formatting should not require changing the Swing window or scheduling algorithm.

### Open-Closed Principle (OCP)

`HallSelectionStrategy` is the extension point. `PlanningService` receives an implementation of this interface. The current implementation is `LargestFirstHallSelectionStrategy`. Another strategy—such as smallest-fit or a department-priority strategy—could be written as another class implementing the same interface and injected into `PlanningService`. The planner can use the new strategy through the same method contract.

## 9. Where is the data stored?

`DataStore` stores the application information in text files ending in `.db`, inside `data/`:

- `students.db`
- `courses.db`
- `halls.db`
- `invigilators.db`
- `exams.db`
- `seats.db`
- `duties.db`
- `audit.db`
- `notifications.db`

On first launch, `seedResourcesIfMissing()` adds sample courses, students, halls, invigilators, and five exam records. It saves those records. On later launches, `load()` reads the existing files rather than reseeding them.

Each field is Base64 URL-encoded before being written, and fields are separated by `|`. This prevents a delimiter inside a name from breaking the record format. It is **not encryption**, and it is not a replacement for a relational database in a production application.

## 10. What does the JAR contain?

`dist/exam-scheduling-seat-allocation.jar` contains compiled `.class` files plus a manifest pointing to `app.ExamSchedulerApp` as the starting class. It does not replace the source code. Keep `src/` and `tests/` in GitHub so the teacher can inspect the implementation.



## 11. Understanding the refreshed GUI styling

The current release includes `src/gui/UiTheme.java`. This helper keeps the palette and Swing styling in one place. `ExamSchedulerApp` calls `UiTheme.install()` before creating the login or main window. `LoginDialog` and `MainFrame` then use its helper methods to create matching buttons, fields, cards, tabs, and tables.

The theme does not change what the program does. For example, a blue **Generate Full Plan** button still calls the same `PlanningService.generatePlan(...)` method. The styling only changes how that `JButton` looks. See `GUI_DESIGN_GUIDE.md` for the walkthrough of the updated visual components.


## 12. Scrolling and smaller displays

Every main role-specific screen is wrapped in an outer `JScrollPane`, so the entire page can move vertically when its form, cards, and tables are taller than the visible area. Use the mouse wheel or drag the vertical scrollbar at the right of the tab content. The outer view uses Swing's `Scrollable` interface: it expands to the available window width but keeps its natural content height so controls below the fold remain reachable.

Tables have their own inner scroll panes so long lists can be moved independently. A small wheel-forwarding listener handles the nested-scroll case: it lets the table scroll while the table has more rows in the requested direction, and it forwards the wheel movement to the whole page once the table reaches its top or bottom. This prevents the page from appearing stuck when the pointer is over a table with no more rows to scroll.

The window size is selected from the usable desktop bounds and its minimum size adapts to that result. The top navigation also uses `SCROLL_TAB_LAYOUT`, so a narrow window can still reach every tab. These are layout improvements only; they do not change the scheduling or CRUD logic.
