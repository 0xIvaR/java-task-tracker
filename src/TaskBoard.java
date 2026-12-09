import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;

public class TaskBoard {
    private static final Color BACKGROUND = new Color(241, 245, 249);
    private static final Color INK = new Color(15, 23, 42);
    private static final Color ACCENT = new Color(29, 78, 216);
    private static final Color BORDER = new Color(203, 213, 225);

    private enum Filter {
        ALL("All tasks"), OPEN("Open"), COMPLETED("Completed");

        private final String label;

        Filter(String label) {
            this.label = label;
        }

        boolean matches(TaskTracker.Task task) {
            return switch (this) {
                case ALL -> true;
                case OPEN -> !task.completed();
                case COMPLETED -> task.completed();
            };
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final JFrame window = new JFrame("Java Task Tracker");
    private final TaskTableModel model;
    private final JTable table;
    private final TableRowSorter<TaskTableModel> sorter;
    private final JTextField search = new JTextField(18);
    private final JComboBox<Filter> filter = new JComboBox<>(Filter.values());
    private final JLabel summary = new JLabel();
    private final JButton edit = new JButton("Edit");
    private final JButton toggle = new JButton("Mark complete");
    private final JButton delete = new JButton("Delete");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new TaskBoard(TaskTracker.loadTasks()).window.setVisible(true);
            } catch (IOException error) {
                JOptionPane.showMessageDialog(
                        null, error.getMessage(), "Could not load tasks", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private TaskBoard(List<TaskTracker.Task> tasks) {
        model = new TaskTableModel(tasks);
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        configureTable();

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        content.add(createHeader(), BorderLayout.NORTH);
        JScrollPane rows = new JScrollPane(table);
        rows.setBorder(BorderFactory.createLineBorder(BORDER));
        content.add(rows, BorderLayout.CENTER);
        content.add(createFooter(), BorderLayout.SOUTH);

        window.setContentPane(content);
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setMinimumSize(new Dimension(710, 380));
        window.setSize(780, 440);
        window.setLocationRelativeTo(null);
        applyFilters();
    }

    private void configureTable() {
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setGridColor(BACKGROUND);
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(INK);
        table.getColumnModel().getColumn(0).setPreferredWidth(460);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 30));
        table.getSelectionModel().addListSelectionListener(event -> updateActions());
    }

    private JPanel createHeader() {
        JLabel title = new JLabel("Java Task Tracker");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 26f));
        title.setForeground(INK);

        JButton add = new JButton("Add task");
        add.setMnemonic(KeyEvent.VK_A);
        add.setBackground(ACCENT);
        add.setForeground(Color.WHITE);
        add.addActionListener(event -> editTask(-1));

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        tools.setOpaque(false);
        JLabel searchLabel = new JLabel("Search");
        searchLabel.setLabelFor(search);
        searchLabel.setDisplayedMnemonic(KeyEvent.VK_S);
        JLabel filterLabel = new JLabel("Status");
        filterLabel.setLabelFor(filter);
        tools.add(searchLabel);
        tools.add(search);
        tools.add(filterLabel);
        tools.add(filter);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent event) { applyFilters(); }
        });
        filter.addActionListener(event -> applyFilters());

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(title, BorderLayout.WEST);
        heading.add(add, BorderLayout.EAST);

        JPanel header = new JPanel(new BorderLayout(0, 14));
        header.setOpaque(false);
        header.add(heading, BorderLayout.NORTH);
        header.add(tools, BorderLayout.CENTER);
        return header;
    }

    private JPanel createFooter() {
        edit.addActionListener(event -> editTask(selectedTaskIndex()));
        toggle.addActionListener(event -> toggleSelectedTask());
        delete.addActionListener(event -> deleteSelectedTask());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.setOpaque(false);
        actions.add(edit);
        actions.add(toggle);
        actions.add(delete);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        summary.setForeground(INK);
        footer.add(summary, BorderLayout.WEST);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void applyFilters() {
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        Filter selectedFilter = (Filter) filter.getSelectedItem();
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends TaskTableModel, ? extends Integer> entry) {
                TaskTracker.Task task = model.tasks.get(entry.getIdentifier());
                return selectedFilter.matches(task) && task.title().toLowerCase(Locale.ROOT).contains(query);
            }
        });
        summary.setText("Showing %d of %d tasks".formatted(table.getRowCount(), model.getRowCount()));
        updateActions();
    }

    private int selectedTaskIndex() {
        int selectedRow = table.getSelectedRow();
        return selectedRow < 0 ? -1 : table.convertRowIndexToModel(selectedRow);
    }

    private void updateActions() {
        int index = selectedTaskIndex();
        boolean selected = index >= 0;
        edit.setEnabled(selected);
        toggle.setEnabled(selected);
        delete.setEnabled(selected);
        toggle.setText(selected && model.tasks.get(index).completed() ? "Reopen" : "Mark complete");
    }

    private void editTask(int index) {
        TaskTracker.Task existing = index < 0 ? null : model.tasks.get(index);
        JTextField title = new JTextField(existing == null ? "" : existing.title(), 26);
        JTextField dueDate = new JTextField(
                existing == null || existing.dueDate() == null ? "" : existing.dueDate().toString(), 12);
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        JLabel titleLabel = new JLabel("Task title");
        titleLabel.setLabelFor(title);
        JLabel dateLabel = new JLabel("Due date (YYYY-MM-DD, optional)");
        dateLabel.setLabelFor(dueDate);
        fields.add(titleLabel);
        fields.add(title);
        fields.add(dateLabel);
        fields.add(dueDate);

        String dialogTitle = existing == null ? "Add task" : "Edit task";
        while (JOptionPane.showConfirmDialog(window, fields, dialogTitle,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String taskTitle = title.getText().strip();
            if (taskTitle.isEmpty()) {
                showError("Enter a task title.");
                continue;
            }
            LocalDate date;
            String dateText = dueDate.getText().strip();
            try {
                date = dateText.isEmpty() ? null : LocalDate.parse(dateText);
            } catch (DateTimeParseException error) {
                showError("Enter a valid date in YYYY-MM-DD format or leave it empty.");
                continue;
            }
            TaskTracker.Task updated = new TaskTracker.Task(taskTitle, existing != null && existing.completed(), date);
            List<TaskTracker.Task> tasks = new ArrayList<>(model.tasks);
            if (existing == null) {
                tasks.add(updated);
            } else {
                tasks.set(index, updated);
            }
            if (save(tasks)) {
                return;
            }
        }
    }

    private void toggleSelectedTask() {
        int index = selectedTaskIndex();
        List<TaskTracker.Task> tasks = new ArrayList<>(model.tasks);
        TaskTracker.Task task = tasks.get(index);
        tasks.set(index, task.withCompleted(!task.completed()));
        save(tasks);
    }

    private void deleteSelectedTask() {
        int index = selectedTaskIndex();
        int result = JOptionPane.showConfirmDialog(window, "Delete the selected task?", "Delete task",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.YES_OPTION) {
            List<TaskTracker.Task> tasks = new ArrayList<>(model.tasks);
            tasks.remove(index);
            save(tasks);
        }
    }

    private boolean save(List<TaskTracker.Task> tasks) {
        try {
            TaskTracker.saveTasks(model.tasks, tasks);
        } catch (IOException error) {
            showError("Could not save tasks. " + error.getMessage());
            return false;
        }
        model.tasks = List.copyOf(tasks);
        model.fireTableDataChanged();
        applyFilters();
        return true;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(window, message, "Task Tracker", JOptionPane.ERROR_MESSAGE);
    }

    @SuppressWarnings("serial")
    private static class TaskTableModel extends AbstractTableModel {
        private static final List<String> COLUMNS = List.of("Task", "Due date", "Status");
        private List<TaskTracker.Task> tasks;

        TaskTableModel(List<TaskTracker.Task> tasks) {
            this.tasks = List.copyOf(tasks);
        }

        @Override public int getRowCount() { return tasks.size(); }
        @Override public int getColumnCount() { return COLUMNS.size(); }
        @Override public String getColumnName(int column) { return COLUMNS.get(column); }
        @Override public Class<?> getColumnClass(int column) { return column == 1 ? LocalDate.class : String.class; }

        @Override
        public Object getValueAt(int row, int column) {
            TaskTracker.Task task = tasks.get(row);
            return switch (column) {
                case 0 -> task.title();
                case 1 -> task.dueDate();
                case 2 -> task.completed() ? "Completed" : "Open";
                default -> throw new IndexOutOfBoundsException(column);
            };
        }
    }
}
