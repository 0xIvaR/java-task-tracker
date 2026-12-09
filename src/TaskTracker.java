import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class TaskTracker {
    private static final Path TASK_FILE = Path.of("tasks.tsv").toAbsolutePath();

    record Task(String title, boolean completed, LocalDate dueDate) {
        Task withCompleted(boolean completed) {
            return new Task(title, completed, dueDate);
        }
    }

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            run(input, loadTasks());
        } catch (IOException error) {
            System.err.println("Could not read or save tasks: " + error.getMessage());
            System.exit(1);
        }
    }

    private static void run(Scanner input, List<Task> tasks) throws IOException {
        System.out.println("Java Task Tracker");
        while (true) {
            System.out.println("\n1. Add task\n2. List tasks\n3. Complete task\n4. Delete task\n5. Exit");
            System.out.print("Choose an option: ");
            if (!input.hasNextLine()) {
                return;
            }

            switch (input.nextLine().strip()) {
                case "1" -> addTask(input, tasks);
                case "2" -> listTasks(tasks);
                case "3" -> updateTask(input, tasks, false);
                case "4" -> updateTask(input, tasks, true);
                case "5" -> { return; }
                default -> System.out.println("Enter a number from 1 to 5.");
            }
        }
    }

    private static void addTask(Scanner input, List<Task> tasks) throws IOException {
        System.out.print("Task title: ");
        if (!input.hasNextLine()) {
            return;
        }
        String title = input.nextLine().strip();
        if (title.isEmpty()) {
            System.out.println("Enter a title before adding a task.");
            return;
        }
        List<Task> updated = new ArrayList<>(tasks);
        updated.add(new Task(title, false, null));
        replaceTasks(tasks, updated);
        System.out.println("Task added.");
    }

    private static void listTasks(List<Task> tasks) {
        if (tasks.isEmpty()) {
            System.out.println("No tasks yet.");
            return;
        }
        for (int index = 0; index < tasks.size(); index++) {
            Task task = tasks.get(index);
            String due = task.dueDate() == null ? "" : " (due " + task.dueDate() + ")";
            System.out.printf("%d. [%s] %s%s%n", index + 1, task.completed() ? "x" : " ", task.title(), due);
        }
    }

    private static void updateTask(Scanner input, List<Task> tasks, boolean delete) throws IOException {
        listTasks(tasks);
        if (tasks.isEmpty()) {
            return;
        }
        System.out.print("Task number: ");
        if (!input.hasNextLine()) {
            return;
        }

        int number;
        try {
            number = Integer.parseInt(input.nextLine().strip());
        } catch (NumberFormatException error) {
            System.out.println("Enter a task number from the list.");
            return;
        }
        if (number < 1 || number > tasks.size()) {
            System.out.println("Enter a task number from the list.");
            return;
        }

        int index = number - 1;
        List<Task> updated = new ArrayList<>(tasks);
        if (delete) {
            updated.remove(index);
        } else {
            updated.set(index, tasks.get(index).withCompleted(true));
        }
        replaceTasks(tasks, updated);
        System.out.println(delete ? "Task deleted." : "Task completed.");
    }

    static List<Task> loadTasks() throws IOException {
        List<Task> tasks = new ArrayList<>();
        if (Files.notExists(TASK_FILE)) {
            return tasks;
        }
        for (String line : Files.readAllLines(TASK_FILE)) {
            String[] fields = line.split("\t", 2);
            try {
                if (fields.length == 2 && validStatus(fields[0])) {
                    tasks.add(new Task(fields[1], fields[0].equals("1"), null));
                    continue;
                }
                if (fields[0].equals("v2")) {
                    String[] row = line.split("\t", 4);
                    if (row.length == 4 && validStatus(row[1])) {
                        LocalDate dueDate = row[2].isEmpty() ? null : LocalDate.parse(row[2]);
                        tasks.add(new Task(row[3], row[1].equals("1"), dueDate));
                        continue;
                    }
                }
            } catch (DateTimeParseException error) {
                throw new IOException("Invalid due date in " + TASK_FILE.getFileName(), error);
            }
            throw new IOException("Invalid row in " + TASK_FILE.getFileName());
        }
        return tasks;
    }

    private static boolean validStatus(String value) {
        return value.equals("0") || value.equals("1");
    }

    private static void replaceTasks(List<Task> tasks, List<Task> updated) throws IOException {
        saveTasks(tasks, updated);
        tasks.clear();
        tasks.addAll(updated);
    }

    static void saveTasks(List<Task> original, List<Task> updated) throws IOException {
        Path lockFile = TASK_FILE.resolveSibling(".tasks.lock");
        try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                FileLock lock = channel.tryLock()) {
            if (lock == null) {
                throw new IOException("Another instance is saving tasks. Try again.");
            }
            if (!loadTasks().equals(original)) {
                throw new IOException("Tasks changed in another instance. Reopen the app to load them.");
            }
            writeTasks(updated);
        } catch (OverlappingFileLockException error) {
            throw new IOException("Another instance is saving tasks. Try again.", error);
        }
    }

    private static void writeTasks(List<Task> tasks) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Task task : tasks) {
            String status = task.completed() ? "1" : "0";
            String dueDate = task.dueDate() == null ? "" : task.dueDate().toString();
            lines.add("v2\t" + status + "\t" + dueDate + "\t" + task.title());
        }

        Path tempFile = Files.createTempFile(TASK_FILE.getParent(), "tasks-", ".tmp");
        try {
            Files.write(tempFile, lines);
            try {
                Files.move(tempFile, TASK_FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error) {
                Files.move(tempFile, TASK_FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
