# Java Task Tracker

A desktop task manager built with Java Swing. Create and edit tasks, assign optional due dates, and track what is open or complete.

![Java Task Tracker desktop app with three example tasks](docs/task-tracker.png)

## Features

- Add, edit, and delete tasks.
- Mark completed work and reopen tasks when needed.
- Search by title, filter by status, and sort by clicking a column heading.
- Save changes automatically to `tasks.tsv` in the current directory.

## Run locally

Install JDK 17 or later. From the repository root, compile and launch the desktop app:

```sh
javac -d out src/TaskTracker.java src/TaskBoard.java
java -cp out TaskBoard
```

Enter dates as `YYYY-MM-DD`, or leave the date field empty. Select a row to edit, complete, reopen, or delete it.

To use the terminal menu, run `java src/TaskTracker.java`. Both interfaces read the same task file, including tasks saved with the original terminal version.

## Code overview

- `TaskBoard.java` defines the desktop interface, table model, search and status filters.
- `TaskTracker.java` defines the task record, terminal menu, and file storage. It writes changes to a temporary file before replacing the task file.
