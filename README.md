# Study Planner

A semester project for **Team Project IT** at Vistula University.

Team: **Rana Betül Karahan — 72546**, **Eyüp Ensar Demirel — 74062**.

Study Planner helps a student record coursework, choose priorities, track progress
and identify unfinished work whose due date has passed. It is a separate Java
application and database; the earlier assignment repositories are unchanged.

## Features

- Create, list, inspect, edit and delete study tasks.
- Store a course, optional notes, optional due date, priority and progress stage.
- Complete a task or reopen it.
- Search titles, courses and notes without case sensitivity.
- Combine search, priority, progress and overdue-only filters.
- Clear all filters and reload the full task list with one button.
- Show earliest deadlines first, with undated work after dated tasks.
- Calculate total, open, completed and overdue counts from the database.
- Save records in H2 across application restarts.
- Show validation errors in the browser and JSON errors in the REST API.

Due dates are calendar dates. A task is overdue when its date is earlier than
today in **Europe/Warsaw** and its status is not `DONE`. A deadline today is not
overdue. A task without a due date is not overdue. Dashboard numbers cover all
tasks; the list count describes the currently filtered view.

The meaningful additions to basic task CRUD are deadline tracking, priorities,
three progress stages, combined search and overdue detection.

## Requirements and running locally

Use **JDK 21** and **Maven 3.6.3 or later**. The first build needs an Internet
connection to download the pinned dependencies. Python 3 is optional for the
additional process-restart check.

From the repository directory:

```sh
mvn clean verify
mvn spring-boot:run
```

Open **http://localhost:8080/**. On Windows, `run.bat` starts the same application;
on Linux/macOS, use `sh run.sh`. Keep the terminal open. Stop with `Ctrl+C`.

The packaged application can also be started after a successful build:

```sh
java -jar target/semester-study-planner-1.0.0.jar
```

The initial database is empty. Add fictional classroom tasks through the form.
Records are stored in `data/study-planner.mv.db`, which is excluded from Git.
Keep the `data` directory when restarting if you want to retain your tasks.

Configuration is read from process environment variables:

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | HTTP port |
| `SERVER_ADDRESS` | `127.0.0.1` | Bind address |
| `DB_URL` | `jdbc:h2:file:./data/study-planner` | Persistent H2 database location |

Use only fictional demonstration data. This local classroom application has no
user authentication. It is intended for a single demonstrator on loopback.

## Architecture and data

```mermaid
flowchart TD
  A["HTML and JavaScript interface"] -->|"JSON over HTTP"| B["TaskController"]
  B --> C["TaskService"]
  C --> D["TaskRepository / JPA"]
  D --> E["H2 database file"]
```

`TaskController` maps HTTP methods and validates request bodies. `TaskService`
applies filters, sorting and overdue rules. `TaskRepository` uses Spring Data
JPA and Hibernate to store `Task` entities in H2. `ApiErrors` provides safe
validation and missing-record responses. The interface uses the same REST API
as the HTTP examples. User-entered text is rendered with `textContent`.

The `study_tasks` table contains an automatically generated BIGINT primary key,
`title`, `course`, `notes`, nullable `due_date`, `priority` and `status`.
Hibernate creates or updates the local table on startup. `database.sql` is a
readable schema reference; it does not need to be run separately.

Priority values: `LOW`, `MEDIUM`, `HIGH`.
Progress values: `TODO`, `IN_PROGRESS`, `DONE`.

The list service loads the classroom dataset and filters it in Java. This keeps
the implementation small and easy to explain; a large multi-user deployment
would need database-side pagination, filtering, authentication and concurrency
control.

## REST API

| Method | Path | Successful response |
|---|---|---|
| GET | `/api/tasks` | `200`, task array |
| GET | `/api/tasks/{id}` | `200`, one task |
| POST | `/api/tasks` | `201`, task and `Location` header |
| PUT | `/api/tasks/{id}` | `200`, updated task |
| DELETE | `/api/tasks/{id}` | `204`, no body |
| GET | `/api/tasks?q=sql&priority=HIGH&status=TODO` | `200`, combined search results |
| GET | `/api/tasks?overdue=true` | `200`, unfinished overdue tasks |
| GET | `/api/tasks/summary` | `200`, live totals and Warsaw date |
| GET | `/api/info` | `200`, project name, version and team IDs |

Example request:

```json
{
  "title": "Review SQL joins",
  "course": "Databases",
  "notes": "Use the fictional classroom tables",
  "dueDate": "2027-01-02",
  "priority": "HIGH",
  "status": "TODO"
}
```

`notes` and `dueDate` can be omitted. For an update, send all fields you want to
keep; `PUT` replaces the editable record. Use the actual ID returned by `POST`.
Missing records return `404`. Invalid dates, JSON, enum/filter values, blank
required text and excessive text lengths return `400`.

Example error:

```json
{"status":404,"message":"Task not found","timestamp":"<server timestamp>"}
```

Example summary shape:

```json
{"total":3,"completed":1,"open":2,"overdue":1,"today":"<Warsaw calendar date>","timeZone":"Europe/Warsaw"}
```

The example numbers describe a possible dataset; the application calculates
the actual values dynamically. Executable request examples are in
[doc/requests.http](doc/requests.http).

## Verification

`mvn clean verify` runs six integration tests against an isolated in-memory H2
database. They cover CRUD, combined filters, overdue boundaries, dashboard
totals, optional fields, trimming, validation, missing records and the public
web page. All six were rerun successfully on **15 December 2026**: zero
failures, zero errors and zero skipped tests.

The current Java sources were also compiled and run as a real application.
Seven HTTP scenarios passed, including a complete process stop and restart
with the same H2 database. The saved task remained available after restart.
The verification used temporary fictional data and did not change normal
planner data. The source snapshot, test cases and compiler-environment details
are recorded in [the verification report](doc/verification-2026-12-15.json).

For a real-process and restart-persistence check after building:

```sh
python3 verify_runtime.py
```

On Windows, `python verify_runtime.py` works when Python is on PATH. The script
uses a temporary database and does not change the normal planner data.

The real browser checks also passed on **15 December 2026**: creating tasks,
combined filters, clearing every filter, editing, completing and reopening,
deleting, blank-title validation, database-backed reload and no JavaScript
page errors. These checks used an isolated browser and temporary fictional
data. See [the browser verification report](doc/browser-verification.json).

## Screenshots

These are actual captures of the running application with fictional data.

### Overview and dashboard

![Study Planner overview](doc/01-overview.png)

### Combined filters

![Search, progress, priority and overdue filters](doc/02-combined-filters.png)

### Editing an existing task

![Task editing form](doc/03-edit-task.png)

## Team contributions

- **Rana Betül Karahan — 72546:** initial application, REST API, persistent H2
  storage, interface, integration tests and documentation, with AI assistance;
  review and merge of the partner contribution.
- **Eyüp Ensar Demirel — 74062:** implemented the **Clear filters** button and
  its JavaScript handler in `index.html` and `app.js`. It resets the search,
  priority, progress and overdue-only controls, then reloads the task list.

Eyüp submitted two commits from his own fork. The contribution was reviewed
and merged into this repository through
[Pull Request #1](https://github.com/RanaKarahan72546/semester-study-planner/pull/1)
on **15 December 2026**. The PR history records the actual authorship and merge.

Both students must understand the submitted implementation. AI assistance in
development is disclosed and does not establish individual competence.

## Demonstration and Platon submission

This version provides a reproducible **local demonstration**, not a public
deployment. The lecturer must accept the local demonstration route where that
agreement is required. Public deployment is mandatory for grades above 3.5.

Follow the [demonstration and study guide](doc/DEMONSTRATION.md) for the exact
startup steps, classroom walkthrough and code explanation. The local demo
address is **http://localhost:8080/** while the application is running on your
computer; this is not an Internet-accessible hosted URL.

After the demonstration arrangements are complete,
submit this semester project's GitHub repository URL in **Semester Project –
Team Project IT**. If the application is deployed publicly, also include its
working application URL. The presentation and earlier laboratory assignments
have their own separate submission areas.

Deadline: **2 January 2027, 23:59, Europe/Warsaw**.
