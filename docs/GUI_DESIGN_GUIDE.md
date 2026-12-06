# GUI Design and Java Swing Integration Guide

## 1. What the current GUI looks like

The application still uses **Java Swing**. The visual style is created by Java code in `src/gui/UiTheme.java`, `src/gui/LoginDialog.java`, and `src/gui/MainFrame.java`; there is no React, HTML application, CSS front end, browser, or web server.

The interface uses a navy header, light-grey background, white cards, blue primary buttons, green publishing buttons, red delete buttons, and navy table headers. Table rows alternate between white and very light grey.

The examination form and planning controls use compact horizontal groups. Each field has its label above its input, which reduces the form height and leaves more vertical space for the tables. The login window uses a compact header, three aligned input rows, and an action footer at the bottom. The role selector has a renderer and a controlled row count so the option text stays aligned.

## 2. GUI files

| File | Responsibility |
|---|---|
| `src/app/ExamSchedulerApp.java` | Entry point. Loads data, creates services, opens the login dialog, then launches the main window after successful login. |
| `src/gui/LoginDialog.java` | Swing `JDialog` for role, user ID, and password input. It calls the authentication service. |
| `src/gui/MainFrame.java` | Swing `JFrame` for the dashboard, role-specific tabs, forms, buttons, tables, and reports. |
| `src/gui/UiTheme.java` | Shared colors, cards, buttons, text fields, combo boxes, table styling, and tab styling. |

`UiTheme` is not another application window. It is a helper used by the two window classes so they look consistent.

## 3. How the login window avoids clipped controls

`LoginDialog` uses a `BorderLayout` root:

- **North:** compact university banner and welcome text.
- **Center:** a white card containing the Account Type, User ID, Password, and validation-message controls.
- **South:** a fixed footer with the demo hint, Exit button, and Sign In button.

Keeping the buttons in the south footer means the main action buttons do not get pushed below the input form when the display is short. The window chooses its initial size using the usable desktop bounds and is resizable. The role selector uses `UserRole.toString()` to display readable names such as “Examination Officer”, not enum constants with underscores.

## 4. How the exam form and records table fit together

`MainFrame.buildExamPanel()` uses an outer `BorderLayout`:

- **North:** the compact exam form card and CRUD buttons.
- **Center:** the records card, which expands into the remaining area.
- **South of the center area:** a short note explaining that changing an exam invalidates the generated plan.

The four form fields are arranged in a one-row `GridLayout`, each using `fieldGroup(label, input)` to place the label above its input. The Add, Update, Delete, and Clear buttons remain separate `JButton` controls. The `JTable` uses `examModel` as its data model. Selecting a row triggers its `ListSelectionListener`, which calls `populateFormFromSelection()` so the values are copied into the fields. The user can then update or delete that selected record.

The table has an inner `JScrollPane`. It displays the records and provides a vertical scrollbar if there are more rows than fit. A fixed preferred viewport size ensures the table is allocated an actual visible area instead of collapsing to a thin strip.

## 5. Whole-page scrolling and table scrolling

Each main navigation tab is wrapped by `makeTabScrollable(...)` in an outer `JScrollPane`. This is the **page scrollbar**. It lets a user reach content lower down the tab on a short display or when Windows display scaling makes controls larger.

Tables have their own inner scroll panes. These are the **table scrollbars** and they move through rows. Mouse-wheel behavior is coordinated:

1. When the pointer is inside a table and the table can scroll in that direction, the table scrolls through its rows.
2. When the pointer is outside a table, the whole page scrolls.
3. When a nested table has reached its top or bottom, the wheel movement is forwarded to the whole page.

The `ScrollableTabContent` helper implements Swing's `Scrollable` interface. It tracks the available viewport width but does not force its full content height to fit the viewport. This allows the outer page to become vertically scrollable without narrowing the controls.

## 6. Other tabs

- `buildPlanPanel()` contains compact planning inputs, Generate/Publish/Export buttons, and nested tabs for hall-wise seating and invigilator duty tables.
- `buildStudentPortal()` displays the student's published schedule. For an officer session, it also provides a student selector.
- `buildInvigilatorPortal()` displays duties for the currently signed-in invigilator.
- `buildResourcesPanel()` displays student/enrolment, course, hall, and invigilator tables.
- `buildAuditPanel()` displays audit history and in-app notifications.

Each table uses `tableScrollPane(...)`, which sets a useful preferred viewport height, background, border, and scroll increments.

## 7. How the Swing GUI calls the Java application logic

The GUI does not implement scheduling rules itself. It collects input and calls Java service methods.

```text
User clicks a Swing button
          |
          v
ActionListener in MainFrame
          |
          v
MainFrame method (for example generatePlan())
          |
          v
PlanningService.generatePlan(...)
          |
          v
AppData is updated and DataStore saves it
          |
          v
MainFrame.refreshAll() updates JTable models and dashboard cards
```

This is a normal Java method-call relationship. There is no HTTP request or separate front-end application.


## 9. Dashboard metric cards and header

The officer dashboard contains four data-driven metric cards: exam records, registered students, available halls, and seat allocations. Their values are refreshed from `AppData` in `MainFrame.refreshDashboard()`; they are not fixed numbers. For example, the Available Halls card displays `data.halls.size()`, so it will show 13 when 13 hall records are present.

Each metric card now uses a `GridBagLayout` with explicit preferred heights for its caption, large numeric value, and description. This gives multi-digit values (such as 18 or 13) enough vertical space on Windows and high-DPI displays. The metric row is also taller to prevent the value labels from being compressed. 
