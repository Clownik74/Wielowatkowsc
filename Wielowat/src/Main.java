import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Main extends JFrame {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/taskmanager";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    JTable table;
    TaskTableModel model;

    JTextField titleField;
    JTextField descField;
    JCheckBox doneCheck;

    JButton loadBtn;
    JButton addBtn;
    JLabel status;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }

    public Main() {
        setTitle("Task Manager (MySQL)");
        setSize(600, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        model = new TaskTableModel();
        table = new JTable(model);

        titleField = new JTextField(10);
        descField = new JTextField(10);
        doneCheck = new JCheckBox("Gotowe");

        loadBtn = new JButton("Wczytaj");
        addBtn = new JButton("Dodaj");
        status = new JLabel("Gotowe");

        JPanel top = new JPanel();
        top.add(loadBtn);
        top.add(new JLabel("Tytuł:"));
        top.add(titleField);
        top.add(new JLabel("Opis:"));
        top.add(descField);
        top.add(doneCheck);
        top.add(addBtn);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        loadBtn.addActionListener(e -> loadTasks());
        addBtn.addActionListener(e -> addTask());
    }

    private Connection connect() throws Exception {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    private void loadTasks() {
        status.setText("Ładowanie...");

        new SwingWorker<List<Task>, Void>() {
            protected List<Task> doInBackground() throws Exception {
                List<Task> list = new ArrayList<>();

                Connection c = connect();
                Statement st = c.createStatement();
                ResultSet rs = st.executeQuery("SELECT * FROM tasks");

                while (rs.next()) {
                    list.add(new Task(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getBoolean("is_done")
                    ));
                }

                c.close();
                return list;
            }

            protected void done() {
                try {
                    model.setTasks(get());
                    status.setText("Wczytano");
                } catch (Exception e) {
                    status.setText("Błąd");
                }
            }
        }.execute();
    }

    private void addTask() {
        String title = titleField.getText();
        String desc = descField.getText();
        boolean done = doneCheck.isSelected();

        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Podaj tytuł!");
            return;
        }

        status.setText("Dodawanie...");

        new SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                Connection c = connect();
                PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO tasks (title, description, is_done) VALUES (?, ?, ?)"
                );
                ps.setString(1, title);
                ps.setString(2, desc);
                ps.setBoolean(3, done);
                ps.executeUpdate();
                c.close();
                return null;
            }

            protected void done() {
                status.setText("Dodano");
                loadTasks();
            }
        }.execute();
    }
}

class Task {
    int id;
    String title;
    String desc;
    boolean done;

    public Task(int id, String title, String desc, boolean done) {
        this.id = id;
        this.title = title;
        this.desc = desc;
        this.done = done;
    }
}

class TaskTableModel extends AbstractTableModel {
    List<Task> tasks = new ArrayList<>();

    public void setTasks(List<Task> t) {
        tasks = t;
        fireTableDataChanged();
    }

    public int getRowCount() { return tasks.size(); }

    public int getColumnCount() { return 4; }

    public String getColumnName(int c) {
        return new String[] {"ID", "Tytuł", "Opis", "Gotowe"}[c];
    }

    public Object getValueAt(int r, int c) {
        Task t = tasks.get(r);
        return switch (c) {
            case 0 -> t.id;
            case 1 -> t.title;
            case 2 -> t.desc;
            default -> t.done;
        };
    }

    public Class<?> getColumnClass(int c) {
        return c == 3 ? Boolean.class : String.class;
    }
}
