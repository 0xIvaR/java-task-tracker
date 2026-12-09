import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class TaskTracker {
    private static final Path TASK_FILE = Path.of("tasks.tsv").toAbsolutePath();

    private record Task(String title, boolean completed) {}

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
        tasks.add(new Task(title, false));
        saveTasks(tasks);
        System.out.println("Task added.");
    }

    private static void listTasks(List<Task> tasks) {
        if (tasks.isEmpty()) {
            System.out.println("No tasks yet.");
            return;
        }
        for (int index = 0; index < tasks.size(); index++) {
            Task task = tasks.get(index);
            System.out.printf("%d. [%s] %s%n", index + 1, task.completed() ? "x" : " ", task.title());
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
        if (delete) {
            tasks.remove(index);
        } else {
            tasks.set(index, new Task(tasks.get(index).title(), true));
        }
        saveTasks(tasks);
        System.out.println(delete ? "Task deleted." : "Task completed.");
    }

    private static List<Task> loadTasks() throws IOException {
        List<Task> tasks = new ArrayList<>();
        if (Files.notExists(TASK_FILE)) {
            return tasks;
        }
        for (String line : Files.readAllLines(TASK_FILE)) {
            String[] fields = line.split("\t", 2);
            if (fields.length != 2 || !(fields[0].equals("0") || fields[0].equals("1"))) {
                throw new IOException("Invalid row in " + TASK_FILE.getFileName());
            }
            tasks.add(new Task(fields[1], fields[0].equals("1")));
        }
        return tasks;
    }

    private static void saveTasks(List<Task> tasks) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Task task : tasks) {
            lines.add((task.completed() ? "1\t" : "0\t") + task.title());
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
