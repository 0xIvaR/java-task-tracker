# Java Task Tracker

A command-line app for managing a personal to-do list. It uses the Java standard library and saves tasks in a local text file between runs.

## Run locally

Install JDK 17 or later. Open a terminal in the repository root and run:

```sh
java src/TaskTracker.java
```

Choose a menu option to add a task, list tasks, mark one complete, or delete one. Use the number shown in the list when selecting a task. The app saves each change to `tasks.tsv` in the current directory.

## How it works

`TaskTracker.java` uses a `Task` record for the title and completion status, an `ArrayList` to manage tasks in memory, and `java.nio.file` to load and save UTF-8 text. Each saved line contains a status and a title separated by a tab.
