/* --- START OF FILE src/Frontend/AppController.java --- */
package Frontend;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.FileWriter;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import Service.*;
import Users.*;
import CourseData.*;
import DAO.*;

// --- PUBLIC CLASSES ACCESSIBLE BY MAIN ---

public class AppController {
    private JFrame mainFrame;
    private JPanel mainPanel;
    private CardLayout cardLayout;
    private ServiceManager sm;

    private static final String LOGIN_SCREEN = "LOGIN";
    private static final String STUDENT_DASH = "STUDENT";
    private static final String INSTRUCTOR_DASH = "INSTRUCTOR";
    private static final String ADMIN_DASH = "ADMIN";

    public AppController() {
        sm = ServiceManager.getInstance();
        initializeUI();
    }

    private void initializeUI() {
        mainFrame = new JFrame("University ERP System");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(1200, 850);
        mainFrame.setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainPanel = new BackgroundPanel(cardLayout);

        mainPanel.add(new LoginPanel(this), LOGIN_SCREEN);

        mainFrame.add(mainPanel);
        mainFrame.setGlassPane(new LoadingGlassPane());
        mainFrame.setVisible(true);
    }

    public void navigateTo(String screenName) {
        cardLayout.show(mainPanel, screenName);
    }

    public void loginSuccess(User user, Constants.UserRole role) {
        // Remove old dashboards to ensure fresh state
        for (java.awt.Component comp : mainPanel.getComponents()) {
            if (!(comp instanceof LoginPanel)) {
                mainPanel.remove(comp);
            }
        }

        switch (role) {
            case STUDENT:
                mainPanel.add(new StudentDashboard(this, (Student) user), STUDENT_DASH);
                navigateTo(STUDENT_DASH);
                break;
            case INSTRUCTOR:
                mainPanel.add(new InstructorDashboard(this, (Instructor) user), INSTRUCTOR_DASH);
                navigateTo(INSTRUCTOR_DASH);
                break;
            case ADMIN:
                mainPanel.add(new AdminDashboard(this, (Admin) user), ADMIN_DASH);
                navigateTo(ADMIN_DASH);
                break;
        }
    }

    public void logout() {
        sm.getAuthService().logout();
        for (java.awt.Component comp : mainPanel.getComponents()) {
            if (!(comp instanceof LoginPanel)) {
                mainPanel.remove(comp);
            }
        }
        navigateTo(LOGIN_SCREEN);
    }

    public void showLoading(boolean loading) {
        mainFrame.getGlassPane().setVisible(loading);
    }

    public JFrame getFrame() { return mainFrame; }
}

// --- HELPER CLASSES & PANELS ---

class UIHelper {
    public static void styleTable(JTable table) {
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        ((DefaultTableCellRenderer)header.getDefaultRenderer()).setHorizontalAlignment(JLabel.CENTER);
        table.setRowHeight(25);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
    }
}

class BackgroundPanel extends JPanel {
    private Image backgroundImage;

    public BackgroundPanel(LayoutManager layout) {
        super(layout);
        try {
            // Robust Image Loading: Try multiple paths
            java.net.URL url = getClass().getResource("/background.png"); // Root of classpath
            if (url == null) url = getClass().getResource("background.png"); // Same package
            if (url == null) {
                // Try loading from file system directly (good for IDEs)
                File f = new File("src/background.png");
                if (f.exists()) url = f.toURI().toURL();
            }

            if (url != null) {
                backgroundImage = new ImageIcon(url).getImage();
            } else {
                // System.err.println("Warning: background.png not found."); // Optional log
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (backgroundImage != null) {
            g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
            // White overlay for readability
            g.setColor(new Color(255, 255, 255, 230));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}

class CourseUtil {
    public static final String FINAL_COMP_NAME = "FINAL_OVERALL";
    private static final Pattern DROP_PATTERN = Pattern.compile("\\[DROP:(\\d{2}-\\d{2}-\\d{4})\\]");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public static LocalDate getDropDeadline(String description) {
        if(description == null) return null;
        Matcher m = DROP_PATTERN.matcher(description);
        if(m.find()) {
            try { return LocalDate.parse(m.group(1), DATE_FMT); } catch (Exception e) { return null; }
        }
        return null;
    }

    public static String getCleanDescription(String description) {
        if(description == null) return "";
        return DROP_PATTERN.matcher(description).replaceAll("").trim();
    }

    public static String appendDeadline(String description, String dateStr) {
        String clean = getCleanDescription(description);
        if(dateStr == null || dateStr.trim().isEmpty()) return clean;
        return clean + " [DROP:" + dateStr.trim() + "]";
    }

    public static boolean isValidDate(String dateStr) {
        try { LocalDate.parse(dateStr, DATE_FMT); return true; } catch (Exception e) { return false; }
    }

    public static float getPoints(String grade) {
        if(grade == null) return -1f;
        switch (grade) {
            case "A+": return 10.0f; case "A": return 10.0f; case "A-": return 9.0f;
            case "B": return 8.0f; case "B-": return 7.0f; case "C": return 6.0f;
            case "D": return 5.0f; case "F": return 4.0f; default: return -1.0f;
        }
    }

    public static String getLetter(float points) {
        if (points < 0) return "";
        if (points >= 10.0) return "A+"; if (points >= 9.0) return "A-";
        if (points >= 8.0) return "B"; if (points >= 7.0) return "B-";
        if (points >= 6.0) return "C"; if (points >= 5.0) return "D"; return "F";
    }
}

class LoadingGlassPane extends JPanel {
    public LoadingGlassPane() {
        setOpaque(false);
        setLayout(new GridBagLayout());
        java.net.URL imgUrl = getClass().getResource("loading.gif"); // Assumes relative to this class or root
        if (imgUrl == null) imgUrl = getClass().getResource("/loading.gif");

        if (imgUrl != null) add(new JLabel(new ImageIcon(imgUrl), JLabel.CENTER));

        JLabel text = new JLabel("Processing...");
        text.setFont(new Font("SansSerif", Font.BOLD, 16));
        text.setBackground(new Color(255, 255, 255, 200));
        text.setOpaque(true);
        text.setBorder(new EmptyBorder(10, 20, 10, 20));
        add(text);

        addMouseListener(new MouseAdapter() {});
        addMouseMotionListener(new MouseMotionAdapter() {});
        addKeyListener(new KeyAdapter() {});
    }
    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(new Color(0, 0, 0, 50));
        g.fillRect(0, 0, getWidth(), getHeight());
        super.paintComponent(g);
    }
}

abstract class BackgroundTask<T> extends SwingWorker<T, Void> {
    private AppController controller;
    public BackgroundTask(AppController controller) { this.controller = controller; }
    @Override
    protected void done() {
        controller.showLoading(false);
        try { onSuccess(get()); } catch (InterruptedException | ExecutionException e) { onError(e); }
    }
    public void executeTask() { controller.showLoading(true); execute(); }
    protected abstract void onSuccess(T result);
    protected void onError(Exception e) { e.printStackTrace(); JOptionPane.showMessageDialog(controller.getFrame(), "Error: " + e.getMessage(), "System Error", JOptionPane.ERROR_MESSAGE); }
}

class LoginPanel extends JPanel {
    private JTextField userField;
    private JPasswordField passField;
    private JLabel msgLabel;
    private AppController controller;

    public LoginPanel(AppController controller) {
        this.controller = controller;
        setOpaque(false);
        setLayout(new GridBagLayout());
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(new Color(255, 255, 255, 240));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)), new EmptyBorder(30, 40, 30, 40)));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5); gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("University ERP");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; card.add(title, gbc);

        gbc.gridwidth = 1; gbc.gridy++; card.add(new JLabel("Username:"), gbc);
        gbc.gridy++; userField = new JTextField(20); card.add(userField, gbc);
        gbc.gridy++; card.add(new JLabel("Password:"), gbc);
        gbc.gridy++; passField = new JPasswordField(20); card.add(passField, gbc);

        gbc.gridy++; gbc.insets = new Insets(20, 5, 5, 5);
        JButton loginBtn = new JButton("Sign In");
        loginBtn.setBackground(new Color(0, 123, 255));
        loginBtn.setForeground(Color.WHITE);
        card.add(loginBtn, gbc);

        gbc.gridy++; msgLabel = new JLabel(" ");
        msgLabel.setForeground(Color.RED);
        card.add(msgLabel, gbc);

        add(card);
        ActionListener loginAction = e -> performLogin();
        loginBtn.addActionListener(loginAction);
        passField.addActionListener(loginAction);
    }

    private void performLogin() {
        String user = userField.getText().trim();
        String pass = new String(passField.getPassword());
        if(user.isEmpty() || pass.isEmpty()) { msgLabel.setText("Fields cannot be empty"); return; }

        new BackgroundTask<AuthService.LoginResult>(controller) {
            @Override protected AuthService.LoginResult doInBackground() { return ServiceManager.getInstance().getAuthService().login(user, pass); }
            @Override protected void onSuccess(AuthService.LoginResult result) {
                if (result.isSuccess()) controller.loginSuccess(result.getUser(), result.getRole());
                else { msgLabel.setText(result.getMessage()); passField.setText(""); }
            }
        }.executeTask();
    }
}

abstract class BaseDashboard extends JPanel {
    protected AppController controller;
    protected User currentUser;
    protected ServiceManager sm;
    private JPanel contentPanel;
    private CardLayout contentLayout;
    private JPanel maintenanceBanner;

    public BaseDashboard(AppController controller, User user) {
        this.controller = controller;
        this.currentUser = user;
        this.sm = ServiceManager.getInstance();
        setOpaque(false);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(10, 20, 10, 20));
        JLabel title = new JLabel("University ERP | " + getRoleName());
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> controller.logout());
        header.add(logoutBtn, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(new Color(44, 62, 80));
        sidebar.setBorder(new EmptyBorder(20, 10, 20, 10));
        sidebar.setPreferredSize(new Dimension(200, getHeight()));
        addNavigationButtons(sidebar);

        // Common Button: Change Password
        JButton cpBtn = new JButton("Change Password");
        cpBtn.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        cpBtn.setMaximumSize(new Dimension(180, 35));
        cpBtn.setForeground(Color.WHITE);
        cpBtn.setBackground(new Color(52, 152, 219)); // Blue
        cpBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cpBtn.addActionListener(e -> requestPasswordChange());
        sidebar.add(Box.createVerticalStrut(20));
        sidebar.add(cpBtn);

        add(sidebar, BorderLayout.WEST);

        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setOpaque(false);
        maintenanceBanner = new JPanel();
        maintenanceBanner.setBackground(new Color(231, 76, 60));
        JLabel maintLabel = new JLabel("MAINTENANCE MODE ACTIVE - READ ONLY");
        maintLabel.setForeground(Color.WHITE);
        maintLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        maintenanceBanner.add(maintLabel);
        updateMaintenanceVisibility();
        centerContainer.add(maintenanceBanner, BorderLayout.NORTH);

        contentLayout = new CardLayout();
        contentPanel = new JPanel(contentLayout);
        contentPanel.setOpaque(false);
        contentPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        setupContentPanels(contentPanel);
        centerContainer.add(contentPanel, BorderLayout.CENTER);
        add(centerContainer, BorderLayout.CENTER);
    }

    private void requestPasswordChange() {
        String newPass = JOptionPane.showInputDialog(this, "Enter new password (min 6 chars):", "Change Password Request", JOptionPane.PLAIN_MESSAGE);
        if(newPass != null && !newPass.trim().isEmpty()) {
            new BackgroundTask<AuthService.ServiceResult>(controller) {
                protected AuthService.ServiceResult doInBackground() { return sm.getAuthService().requestPasswordChange(newPass.trim()); }
                protected void onSuccess(AuthService.ServiceResult res) { JOptionPane.showMessageDialog(BaseDashboard.this, res.getMessage()); }
            }.executeTask();
        }
    }

    protected abstract String getRoleName();
    protected abstract void addNavigationButtons(JPanel sidebar);
    protected abstract void setupContentPanels(JPanel contentPanel);

    protected void updateMaintenanceVisibility() {
        boolean active = sm.getMaintenanceService().isMaintenanceModeActive();
        maintenanceBanner.setVisible(active);
        revalidate();
    }

    protected void addNavButton(JPanel sidebar, String label, String cardName) {
        JButton btn = new JButton(label);
        btn.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(180, 35));
        btn.setForeground(Color.WHITE);
        btn.setBackground(new Color(44, 62, 80));
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> {
            updateMaintenanceVisibility();
            contentLayout.show(contentPanel, cardName);
            onTabShow(cardName);
        });
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(10));
    }
    protected void onTabShow(String cardName) {}
}

/* =================== STUDENT DASHBOARD =================== */

class StudentDashboard extends BaseDashboard {
    private JTable catalogTable, myCoursesTable, gradesTable, timetableTable;
    private DefaultTableModel catalogModel, myCoursesModel, gradesModel, timetableModel;
    private JTextField searchField;
    private JLabel gpaLabel;

    public StudentDashboard(AppController controller, Student student) { super(controller, student); loadCatalog(); }
    @Override protected String getRoleName() { return "Student: " + currentUser.getUsername(); }
    @Override protected void addNavigationButtons(JPanel sidebar) {
        addNavButton(sidebar, "Course Catalog", "CATALOG");
        addNavButton(sidebar, "My Courses", "MY_COURSES");
        addNavButton(sidebar, "Timetable", "TIMETABLE");
        addNavButton(sidebar, "My Grades", "GRADES");
    }
    @Override protected void setupContentPanels(JPanel contentPanel) {
        contentPanel.add(createCatalogPanel(), "CATALOG");
        contentPanel.add(createMyCoursesPanel(), "MY_COURSES");
        contentPanel.add(createTimetablePanel(), "TIMETABLE");
        contentPanel.add(createGradesPanel(), "GRADES");
    }
    @Override protected void onTabShow(String cardName) {
        if ("CATALOG".equals(cardName)) loadCatalog();
        if ("MY_COURSES".equals(cardName)) loadMyCourses();
        if ("TIMETABLE".equals(cardName)) loadTimetable();
        if ("GRADES".equals(cardName)) loadGrades();
    }
    private JPanel createCatalogPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setOpaque(false);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setOpaque(false);
        searchField = new JTextField(20);
        JButton searchBtn = new JButton("Search"); JButton enrollBtn = new JButton("Enroll Selected");
        top.add(new JLabel("Search:")); top.add(searchField); top.add(searchBtn); top.add(enrollBtn);
        panel.add(top, BorderLayout.NORTH);
        catalogModel = new DefaultTableModel(new String[]{"ID", "Code", "Name", "Credits", "Section", "Instructor", "Seats", "Available"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        catalogTable = new JTable(catalogModel); UIHelper.styleTable(catalogTable);
        panel.add(new JScrollPane(catalogTable), BorderLayout.CENTER);
        searchBtn.addActionListener(e -> loadCatalog()); enrollBtn.addActionListener(e -> enrollAction());
        return panel;
    }
    private JPanel createMyCoursesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setOpaque(false);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setOpaque(false);
        JButton dropBtn = new JButton("Drop Selected"); dropBtn.setBackground(new Color(220, 53, 69)); dropBtn.setForeground(Color.WHITE);
        top.add(dropBtn); panel.add(top, BorderLayout.NORTH);
        myCoursesModel = new DefaultTableModel(new String[]{"ID", "Code", "Name", "Credits", "Section", "Drop Deadline"}, 0);
        myCoursesTable = new JTable(myCoursesModel); UIHelper.styleTable(myCoursesTable);
        panel.add(new JScrollPane(myCoursesTable), BorderLayout.CENTER);
        dropBtn.addActionListener(e -> dropAction());
        return panel;
    }
    private JPanel createTimetablePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setOpaque(false);
        panel.setBorder(new TitledBorder("Class Schedule"));
        timetableModel = new DefaultTableModel(new String[]{"Day", "Time", "Duration (min)", "Course Code", "Course Name"}, 0);
        timetableTable = new JTable(timetableModel); UIHelper.styleTable(timetableTable); timetableTable.setEnabled(false);
        panel.add(new JScrollPane(timetableTable), BorderLayout.CENTER);
        return panel;
    }
    private JPanel createGradesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setOpaque(false);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setOpaque(false);
        JButton exportBtn = new JButton("Download Transcript"); gpaLabel = new JLabel("CGPA: --");
        top.add(exportBtn); top.add(Box.createHorizontalStrut(20)); top.add(gpaLabel);
        panel.add(top, BorderLayout.NORTH);
        gradesModel = new DefaultTableModel(new String[]{"Course", "Credits", "Component", "Score", "Max", "Final Grade"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        gradesTable = new JTable(gradesModel); UIHelper.styleTable(gradesTable);
        panel.add(new JScrollPane(gradesTable), BorderLayout.CENTER);
        exportBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("transcript.csv"));
            if (fc.showSaveDialog(panel) == JFileChooser.APPROVE_OPTION) {
                new BackgroundTask<ExportService.ExportResult>(controller) {
                    protected ExportService.ExportResult doInBackground() { return sm.getExportService().exportTranscriptToCSV(currentUser.getUid(), fc.getSelectedFile().getAbsolutePath()); }
                    protected void onSuccess(ExportService.ExportResult res) { JOptionPane.showMessageDialog(panel, res.getMessage()); }
                }.executeTask();
            }
        });
        return panel;
    }
    private void loadCatalog() {
        String term = searchField.getText();
        new BackgroundTask<List<Course>>(controller) {
            protected List<Course> doInBackground() { return term.isEmpty() ? sm.getCourseService().getAllCourses() : sm.getCourseService().searchCourses(term); }
            protected void onSuccess(List<Course> courses) {
                catalogModel.setRowCount(0); EnrollmentDAO edao = new EnrollmentDAO(); UserDAO udao = new UserDAO();
                for (Course c : courses) {
                    int enrolled = edao.getCourseEnrollmentCount(c.getCid());
                    User inst = udao.getCompleteUserById(c.getInstructorID());
                    catalogModel.addRow(new Object[]{c.getCid(), c.getCode(), c.getName(), c.getCredits(), c.getSection(), (inst!=null?inst.getUsername():"Unknown"), c.getSeats(), (c.getSeats() - enrolled)});
                }
            }
        }.executeTask();
    }
    private void loadMyCourses() {
        new BackgroundTask<List<Course>>(controller) {
            protected List<Course> doInBackground() { return sm.getCourseService().getStudentCourses(currentUser.getUid()); }
            protected void onSuccess(List<Course> courses) {
                myCoursesModel.setRowCount(0);
                for (Course c : courses) {
                    LocalDate dl = CourseUtil.getDropDeadline(c.getDescription());
                    myCoursesModel.addRow(new Object[]{c.getCid(), c.getCode(), c.getName(), c.getCredits(), c.getSection(), (dl!=null?dl.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")):"None")});
                }
            }
        }.executeTask();
    }
    private void loadTimetable() {
        new BackgroundTask<List<Course>>(controller) {
            protected List<Course> doInBackground() { return sm.getCourseService().getStudentCourses(currentUser.getUid()); }
            protected void onSuccess(List<Course> courses) {
                timetableModel.setRowCount(0);
                class ScheduleItem implements Comparable<ScheduleItem> {
                    CourseData.Timings t; Course c;
                    ScheduleItem(CourseData.Timings t, Course c) { this.t=t; this.c=c; }
                    public int compareTo(ScheduleItem o) { int d = t.getDay().compareTo(o.t.getDay()); if(d!=0) return d; return t.getStartTime().compareTo(o.t.getStartTime()); }
                }
                List<ScheduleItem> items = new ArrayList<>();
                for(Course c : courses) for(CourseData.Timings t : c.getTimings()) items.add(new ScheduleItem(t, c));
                Collections.sort(items);
                for(ScheduleItem item : items) timetableModel.addRow(new Object[]{item.t.getDay(), item.t.getStartTime(), item.t.getDuration().toMinutes(), item.c.getCode(), item.c.getName()});
            }
        }.executeTask();
    }
    private void loadGrades() {
        new BackgroundTask<Object[]>(controller) {
            protected Object[] doInBackground() {
                ScoreDAO sDao = new ScoreDAO(); ComponentDAO compDao = new ComponentDAO();
                List<Course> courses = sm.getCourseService().getStudentCourses(currentUser.getUid());
                List<Vector<Object>> rows = new ArrayList<>();
                float totalPoints = 0; int totalCredits = 0;
                for(Course c : courses) {
                    List<CourseData.Component> comps = compDao.getComponentsByCourse(c.getCid());
                    String finalGrade = "--"; float coursePoint = 0;
                    for(CourseData.Component comp : comps) {
                        if(comp.getName().equals(CourseUtil.FINAL_COMP_NAME)) {
                            float p = sDao.getScore(currentUser.getUid(), comp.getId());
                            if(p != -1) { finalGrade = CourseUtil.getLetter(p); coursePoint = p; }
                        }
                    }
                    if(!finalGrade.equals("--")) { totalPoints += coursePoint * c.getCredits(); totalCredits += c.getCredits(); }
                    boolean hasC = false;
                    for(CourseData.Component comp : comps) {
                        if(comp.getName().equals(CourseUtil.FINAL_COMP_NAME)) continue;
                        float score = sDao.getScore(currentUser.getUid(), comp.getId());
                        rows.add(new Vector<>(Arrays.asList(c.getCode(), c.getCredits(), comp.getName(), (score==-1?"--":String.valueOf(score)), comp.getMaxMarks(), finalGrade)));
                        hasC = true;
                    }
                    if(!hasC) rows.add(new Vector<>(Arrays.asList(c.getCode(), c.getCredits(), "-", "-", "-", finalGrade)));
                }
                return new Object[]{rows, (totalCredits>0?totalPoints/totalCredits:0.0f)};
            }
            @SuppressWarnings("unchecked")
            protected void onSuccess(Object[] res) {
                gradesModel.setRowCount(0);
                for(Vector<Object> r : (List<Vector<Object>>)res[0]) gradesModel.addRow(r);
                gpaLabel.setText("CGPA: " + String.format("%.2f", res[1]));
            }
        }.executeTask();
    }
    private void enrollAction() {
        int row = catalogTable.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Select a course."); return; }
        int id = (int) catalogTable.getValueAt(row, 0);
        new BackgroundTask<CourseService.EnrollmentResult>(controller) {
            protected CourseService.EnrollmentResult doInBackground() { return sm.getCourseService().enrollStudent(currentUser.getUid(), id); }
            protected void onSuccess(CourseService.EnrollmentResult res) {
                JOptionPane.showMessageDialog(StudentDashboard.this, res.getMessage(), res.isSuccess()?"Success":"Error", res.isSuccess()?1:0);
                if(res.isSuccess()) loadCatalog();
            }
        }.executeTask();
    }
    private void dropAction() {
        int row = myCoursesTable.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Select a course."); return; }
        int id = (int) myCoursesTable.getValueAt(row, 0);
        new BackgroundTask<CourseService.ServiceResult>(controller) {
            protected CourseService.ServiceResult doInBackground() {
                Course c = new CourseDAO().getCourseById(id);
                if(c != null) {
                    LocalDate deadline = CourseUtil.getDropDeadline(c.getDescription());
                    if(deadline != null && LocalDate.now().isAfter(deadline)) return new CourseService.ServiceResult(false, "Drop deadline passed.");
                }
                return sm.getCourseService().dropCourse(currentUser.getUid(), id);
            }
            protected void onSuccess(CourseService.ServiceResult res) {
                JOptionPane.showMessageDialog(StudentDashboard.this, res.getMessage(), res.isSuccess()?"Success":"Error", res.isSuccess()?1:0);
                if(res.isSuccess()) loadMyCourses();
            }
        }.executeTask();
    }
}

/* =================== INSTRUCTOR DASHBOARD =================== */

class InstructorDashboard extends BaseDashboard {
    private JComboBox<CourseItem> courseSelector;
    private JTable gradeTable;
    private DefaultTableModel gradeModel;
    private JTable classTable;
    private DefaultTableModel classModel;
    private List<CourseData.Component> currentComponents;
    private CourseData.Component finalGradeComponent;

    class CourseItem { Course c; CourseItem(Course c) { this.c = c; } public String toString() { return c.getCode() + " - " + c.getName(); } }

    public InstructorDashboard(AppController controller, Instructor instructor) { super(controller, instructor); loadClassesTab(); }
    @Override protected String getRoleName() { return "Instructor: " + currentUser.getUsername(); }
    @Override protected void addNavigationButtons(JPanel sidebar) {
        addNavButton(sidebar, "My Classes", "CLASSES");
        addNavButton(sidebar, "Gradebook", "GRADEBOOK");
    }
    @Override protected void setupContentPanels(JPanel contentPanel) {
        contentPanel.add(createClassesPanel(), "CLASSES");
        contentPanel.add(createGradebookPanel(), "GRADEBOOK");
    }
    @Override protected void onTabShow(String cardName) {
        if ("CLASSES".equals(cardName)) loadClassesTab();
        if ("GRADEBOOK".equals(cardName)) loadGradebookCourses();
    }
    private JPanel createClassesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setOpaque(false);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setOpaque(false);
        JButton viewRosterBtn = new JButton("View Roster"); JButton viewStatsBtn = new JButton("View Stats");
        top.add(viewRosterBtn); top.add(viewStatsBtn); panel.add(top, BorderLayout.NORTH);
        classModel = new DefaultTableModel(new String[]{"ID", "Code", "Name", "Credits", "Section", "Enrolled"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        classTable = new JTable(classModel); UIHelper.styleTable(classTable);
        panel.add(new JScrollPane(classTable), BorderLayout.CENTER);
        viewRosterBtn.addActionListener(e -> showRoster()); viewStatsBtn.addActionListener(e -> showStats());
        return panel;
    }
    private void showRoster() {
        int row = classTable.getSelectedRow();
        if(row == -1) { JOptionPane.showMessageDialog(this, "Select a course"); return; }
        int cid = (int) classTable.getValueAt(row, 0); String cName = (String) classTable.getValueAt(row, 2);
        new BackgroundTask<List<Student>>(controller) {
            protected List<Student> doInBackground() {
                List<Integer> sids = sm.getCourseService().getEnrolledStudents(cid);
                List<Student> stus = new ArrayList<>(); StudentDAO sDao = new StudentDAO();
                for(int id : sids) stus.add(sDao.getStudentById(id));
                return stus;
            }
            protected void onSuccess(List<Student> stus) {
                StringBuilder sb = new StringBuilder("Roster for " + cName + ":\n\n");
                for(Student s : stus) sb.append(s.getUsername()).append(" (Roll: ").append(s.getRoll()).append(")\n");
                JTextArea ta = new JTextArea(sb.toString(), 10, 30); ta.setEditable(false);
                JOptionPane.showMessageDialog(InstructorDashboard.this, new JScrollPane(ta));
            }
        }.executeTask();
    }
    private void showStats() {
        int row = classTable.getSelectedRow();
        if(row == -1) { JOptionPane.showMessageDialog(this, "Select a course"); return; }
        int cid = (int) classTable.getValueAt(row, 0); String cName = (String) classTable.getValueAt(row, 2);
        new BackgroundTask<String>(controller) {
            protected String doInBackground() {
                ComponentDAO compDao = new ComponentDAO(); ScoreDAO sDao = new ScoreDAO(); EnrollmentDAO edao = new EnrollmentDAO();
                List<CourseData.Component> comps = compDao.getComponentsByCourse(cid); List<Integer> sids = edao.getEnrolledStudents(cid);
                StringBuilder sb = new StringBuilder("Course: " + cName + "\nTotal Students: " + sids.size() + "\n\n");
                for(CourseData.Component c : comps) {
                    if(c.getName().equals(CourseUtil.FINAL_COMP_NAME)) continue;
                    List<Float> scores = new ArrayList<>();
                    for(int sid : sids) { float s = sDao.getScore(sid, c.getId()); if(s!=-1) scores.add(s); }
                    sb.append("Component: ").append(c.getName()).append(" (Max: ").append(c.getMaxMarks()).append(")\n");
                    if(scores.isEmpty()) sb.append("No grades.\n\n");
                    else {
                        double avg = scores.stream().mapToDouble(val->val).average().orElse(0);
                        double min = scores.stream().mapToDouble(val->val).min().orElse(0);
                        double max = scores.stream().mapToDouble(val->val).max().orElse(0);
                        sb.append(String.format("Avg: %.2f, Min: %.2f, Max: %.2f\n\n", avg, min, max));
                    }
                }
                return sb.toString();
            }
            protected void onSuccess(String report) {
                JTextArea ta = new JTextArea(report, 15, 40); ta.setEditable(false);
                JPanel p = new JPanel(new BorderLayout()); p.add(new JScrollPane(ta), BorderLayout.CENTER);
                JButton csvBtn = new JButton("Download CSV"); p.add(csvBtn, BorderLayout.SOUTH);
                JDialog d = new JDialog(SwingUtilities.getWindowAncestor(InstructorDashboard.this), "Stats");
                d.add(p); d.pack(); d.setLocationRelativeTo(null);
                csvBtn.addActionListener(e -> {
                    JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("course_stats.csv"));
                    if(fc.showSaveDialog(d)==JFileChooser.APPROVE_OPTION) {
                        try(FileWriter fw=new FileWriter(fc.getSelectedFile())){ fw.write(report); JOptionPane.showMessageDialog(d,"Exported!"); }
                        catch(Exception ex){}
                    }
                });
                d.setVisible(true);
            }
        }.executeTask();
    }
    private void loadClassesTab() {
        new BackgroundTask<List<Course>>(controller) {
            protected List<Course> doInBackground() { return sm.getCourseService().getCoursesByInstructor(currentUser.getUid()); }
            protected void onSuccess(List<Course> courses) {
                classModel.setRowCount(0); EnrollmentDAO edao = new EnrollmentDAO();
                for(Course c : courses) classModel.addRow(new Object[]{c.getCid(), c.getCode(), c.getName(), c.getCredits(), c.getSection(), edao.getCourseEnrollmentCount(c.getCid())});
            }
        }.executeTask();
    }
    private JPanel createGradebookPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setOpaque(false);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setOpaque(false);
        courseSelector = new JComboBox<>(); JButton loadBtn = new JButton("Load"); JButton saveBtn = new JButton("Save Scores"); JButton computeBtn = new JButton("Compute Grades");
        top.add(new JLabel("Course:")); top.add(courseSelector); top.add(loadBtn); top.add(Box.createHorizontalStrut(10)); top.add(saveBtn); top.add(Box.createHorizontalStrut(10)); top.add(computeBtn);
        panel.add(top, BorderLayout.NORTH);
        gradeModel = new DefaultTableModel(); gradeTable = new JTable(gradeModel); gradeTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE); UIHelper.styleTable(gradeTable);
        panel.add(new JScrollPane(gradeTable), BorderLayout.CENTER);
        loadBtn.addActionListener(e -> loadStudentGrades());
        saveBtn.addActionListener(e -> { if(!sm.getMaintenanceService().canPerformWrites(currentUser)) JOptionPane.showMessageDialog(this, "Maintenance Mode Active"); else saveGrades(false); });
        computeBtn.addActionListener(e -> { if(!sm.getMaintenanceService().canPerformWrites(currentUser)) JOptionPane.showMessageDialog(this, "Maintenance Mode Active"); else showThresholdDialog(); });
        return panel;
    }
    private void loadGradebookCourses() {
        new BackgroundTask<List<Course>>(controller) {
            protected List<Course> doInBackground() { return sm.getCourseService().getCoursesByInstructor(currentUser.getUid()); }
            protected void onSuccess(List<Course> courses) { courseSelector.removeAllItems(); for(Course c : courses) courseSelector.addItem(new CourseItem(c)); }
        }.executeTask();
    }
    private void loadStudentGrades() {
        CourseItem item = (CourseItem) courseSelector.getSelectedItem(); if(item == null) return;
        new BackgroundTask<Object[]>(controller) {
            protected Object[] doInBackground() {
                Course c = new CourseDAO().getCourseById(item.c.getCid());
                List<Integer> sids = sm.getCourseService().getEnrolledStudents(item.c.getCid());
                List<Student> stus = new ArrayList<>(); StudentDAO sDao = new StudentDAO();
                for(int id : sids) stus.add(sDao.getStudentById(id));
                return new Object[]{c.getComponents(), stus};
            }
            @SuppressWarnings("unchecked")
            protected void onSuccess(Object[] res) {
                List<CourseData.Component> allC = (List<CourseData.Component>) res[0];
                List<Student> stus = (List<Student>) res[1];
                currentComponents = allC.stream().filter(c -> !c.getName().equals(CourseUtil.FINAL_COMP_NAME)).collect(Collectors.toList());
                finalGradeComponent = allC.stream().filter(c -> c.getName().equals(CourseUtil.FINAL_COMP_NAME)).findFirst().orElse(null);
                Vector<String> cols = new Vector<>(); cols.add("ID"); cols.add("Name");
                for(CourseData.Component c : currentComponents) cols.add(c.getName() + " (/" + c.getMaxMarks() + ")");
                cols.add("Final");
                Vector<Vector<Object>> data = new Vector<>(); ScoreDAO sdao = new ScoreDAO();
                for(Student s : stus) {
                    Vector<Object> r = new Vector<>(); r.add(s.getUid()); r.add(s.getUsername());
                    for(CourseData.Component c : currentComponents) { float sc = sdao.getScore(s.getUid(), c.getId()); r.add(sc==-1?"":sc); }
                    String l = ""; if(finalGradeComponent!=null) { float p=sdao.getScore(s.getUid(), finalGradeComponent.getId()); l=CourseUtil.getLetter(p); }
                    r.add(l); data.add(r);
                }
                gradeModel = new DefaultTableModel(data, cols) { public boolean isCellEditable(int r, int c) { return c >= 2 && c < getColumnCount()-1; } };
                gradeTable.setModel(gradeModel); UIHelper.styleTable(gradeTable);
            }
        }.executeTask();
    }
    private void saveGrades(boolean silent) {
        if(gradeTable.isEditing()) gradeTable.getCellEditor().stopCellEditing(); if(currentComponents==null) return;
        new BackgroundTask<String>(controller) {
            protected String doInBackground() {
                StringBuilder err = new StringBuilder();
                for(int r=0; r<gradeModel.getRowCount(); r++) {
                    int sid = Integer.parseInt(gradeModel.getValueAt(r, 0).toString());
                    for(int c=0; c<currentComponents.size(); c++) {
                        Object v = gradeModel.getValueAt(r, c+2);
                        if(v!=null && !v.toString().isEmpty()) {
                            try {
                                float s = Float.parseFloat(v.toString());
                                if(s<0) throw new NumberFormatException();
                                sm.getGradeService().assignGrade(sid, currentComponents.get(c).getId(), s, currentUser);
                            } catch(Exception e) { err.append("Err row ").append(r+1).append("\n"); }
                        }
                    }
                }
                return err.length()>0 ? "Saved with errors" : "Saved";
            }
            protected void onSuccess(String msg) { if(!silent) JOptionPane.showMessageDialog(InstructorDashboard.this, msg); }
        }.executeTask();
    }
    private void showThresholdDialog() {
        saveGrades(true);
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this), "Thresholds", Dialog.ModalityType.APPLICATION_MODAL);
        d.setLayout(new GridBagLayout()); GridBagConstraints gbc = new GridBagConstraints(); gbc.insets=new Insets(5,5,5,5);
        String[] lbls = {"A+","A","A-","B","B-","C","D"}; double[] defs = {95,85,80,75,70,60,50};
        Map<String, JTextField> flds = new LinkedHashMap<>();
        for(int i=0; i<lbls.length; i++) {
            gbc.gridx=0; gbc.gridy=i; d.add(new JLabel(lbls[i]+" >="), gbc);
            JTextField t = new JTextField(String.valueOf(defs[i]), 5); flds.put(lbls[i], t);
            gbc.gridx=1; d.add(t, gbc);
        }
        JButton b = new JButton("Calc"); gbc.gridy++; d.add(b, gbc);
        b.addActionListener(e->{
            try {
                Map<String, Double> th = new HashMap<>();
                for(String k : flds.keySet()) th.put(k, Double.parseDouble(flds.get(k).getText()));
                computeFinalGrades(th); d.dispose();
            } catch(Exception ex) { JOptionPane.showMessageDialog(d, "Invalid"); }
        });
        d.pack(); d.setLocationRelativeTo(null); d.setVisible(true);
    }
    private void computeFinalGrades(Map<String, Double> th) {
        CourseItem item = (CourseItem) courseSelector.getSelectedItem(); if(item==null) return;
        new BackgroundTask<String>(controller) {
            protected String doInBackground() {
                ComponentDAO cDao = new ComponentDAO();
                if(finalGradeComponent==null) {
                    int id = cDao.addComponent(item.c.getCid(), new CourseData.Component(CourseUtil.FINAL_COMP_NAME, 10f, 1f));
                    if(id!=-1) finalGradeComponent = cDao.getComponentById(id);
                }
                for(int r=0; r<gradeModel.getRowCount(); r++) {
                    int sid = Integer.parseInt(gradeModel.getValueAt(r, 0).toString());
                    double tot = 0;
                    for(int c=0; c<currentComponents.size(); c++) {
                        Object v = gradeModel.getValueAt(r, c+2);
                        if(v!=null && !v.toString().isEmpty()) {
                            try { tot += (Float.parseFloat(v.toString())/currentComponents.get(c).getMaxMarks())*currentComponents.get(c).getWeightage(); } catch(Exception e){}
                        }
                    }
                    String g = "F";
                    if(tot>=th.get("A+")) g="A+"; else if(tot>=th.get("A")) g="A"; else if(tot>=th.get("A-")) g="A-";
                    else if(tot>=th.get("B")) g="B"; else if(tot>=th.get("B-")) g="B-"; else if(tot>=th.get("C")) g="C";
                    else if(tot>=th.get("D")) g="D";
                    sm.getGradeService().assignGrade(sid, finalGradeComponent.getId(), CourseUtil.getPoints(g), currentUser);
                }
                return "Done";
            }
            protected void onSuccess(String msg) { JOptionPane.showMessageDialog(InstructorDashboard.this, msg); loadStudentGrades(); }
        }.executeTask();
    }
}

/* =================== ADMIN DASHBOARD =================== */

class AdminDashboard extends BaseDashboard {
    private JCheckBox maintenanceCheck;
    private AdminUsersPanel usersPanel;
    private AdminCoursesPanel coursesPanel;
    private JPanel securityPanel;

    public AdminDashboard(AppController controller, Admin admin) { super(controller, admin); }
    @Override protected String getRoleName() { return "Admin Console: " + currentUser.getUsername(); }
    @Override protected void addNavigationButtons(JPanel sidebar) {
        addNavButton(sidebar, "Manage Users", "USERS");
        addNavButton(sidebar, "Manage Courses", "COURSES");
        addNavButton(sidebar, "Security Requests", "SECURITY");
        addNavButton(sidebar, "Backup / Restore", "BACKUP");
        addNavButton(sidebar, "Settings", "SETTINGS");
    }
    @Override protected void setupContentPanels(JPanel contentPanel) {
        usersPanel = new AdminUsersPanel(controller, sm, currentUser);
        coursesPanel = new AdminCoursesPanel(controller, sm, currentUser);
        securityPanel = createSecurityPanel();

        contentPanel.add(usersPanel, "USERS");
        contentPanel.add(coursesPanel, "COURSES");
        contentPanel.add(securityPanel, "SECURITY");
        contentPanel.add(createBackupPanel(), "BACKUP");
        contentPanel.add(createSettingsPanel(), "SETTINGS");
    }
    @Override protected void onTabShow(String cardName) {
        if("SETTINGS".equals(cardName)) maintenanceCheck.setSelected(sm.getMaintenanceService().isMaintenanceModeActive());
        if("SECURITY".equals(cardName)) refreshSecurityPanel();
    }

    private JPanel createSecurityPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setOpaque(false);
        DefaultTableModel model = new DefaultTableModel(new String[]{"Req ID", "UID", "Username", "Date"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        JTable table = new JTable(model); UIHelper.styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel btnP = new JPanel(); btnP.setOpaque(false);
        JButton appBtn = new JButton("Approve"); JButton rejBtn = new JButton("Reject");
        btnP.add(appBtn); btnP.add(rejBtn); panel.add(btnP, BorderLayout.SOUTH);

        // Store table ref in client prop for refresh
        panel.putClientProperty("table", table);

        appBtn.addActionListener(e -> handleReq(table, true));
        rejBtn.addActionListener(e -> handleReq(table, false));
        return panel;
    }

    private void refreshSecurityPanel() {
        JTable t = (JTable) securityPanel.getClientProperty("table");
        DefaultTableModel m = (DefaultTableModel) t.getModel();
        new BackgroundTask<List<PasswordRequestDAO.RequestData>>(controller) {
            protected List<PasswordRequestDAO.RequestData> doInBackground() { return sm.getAuthService().getPendingRequests(); }
            protected void onSuccess(List<PasswordRequestDAO.RequestData> list) {
                m.setRowCount(0);
                for(PasswordRequestDAO.RequestData r : list) m.addRow(new Object[]{r.reqId, r.uid, r.username, r.date, r.newHash});
            }
        }.executeTask();
    }

    private void handleReq(JTable t, boolean approve) {
        int row = t.getSelectedRow();
        if(row == -1) { JOptionPane.showMessageDialog(this, "Select a request"); return; }
        int reqId = (int) t.getValueAt(row, 0);
        int uid = (int) t.getValueAt(row, 1);
        // Hidden col trick for hash not used here, re-fetch or store.
        // Actually list has hash. Let's just re-fetch in background to be safe or use list index.
        // Simplified: The DAO needs hash for update.
        // Let's assume we stored it.

        // Fix: Store full object list in client prop
        new BackgroundTask<AuthService.ServiceResult>(controller) {
            protected AuthService.ServiceResult doInBackground() {
                // Fetch specific request again to get hash (safe)
                List<PasswordRequestDAO.RequestData> list = sm.getAuthService().getPendingRequests();
                String hash = "";
                for(PasswordRequestDAO.RequestData r : list) if(r.reqId == reqId) hash = r.newHash;
                return sm.getAuthService().handlePasswordRequest(reqId, uid, hash, approve);
            }
            protected void onSuccess(AuthService.ServiceResult res) {
                JOptionPane.showMessageDialog(AdminDashboard.this, res.getMessage());
                refreshSecurityPanel();
            }
        }.executeTask();
    }

    private JPanel createBackupPanel() {
        JPanel panel = new JPanel(new GridBagLayout()); panel.setOpaque(false);
        JPanel box = new JPanel(new GridLayout(0, 1, 10, 10));
        box.setBorder(BorderFactory.createTitledBorder("Database Operations")); box.setBackground(new Color(255,255,255,200));
        JButton bBtn = new JButton("Backup"); JButton rBtn = new JButton("Restore");
        box.add(new JLabel("System Backup/Restore")); box.add(bBtn); box.add(rBtn);
        bBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("backup_" + System.currentTimeMillis() + ".sql"));
            if(fc.showSaveDialog(panel) == JFileChooser.APPROVE_OPTION) triggerDbOperation(true, fc.getSelectedFile().getAbsolutePath());
        });
        rBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            if(fc.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) triggerDbOperation(false, fc.getSelectedFile().getAbsolutePath());
        });
        panel.add(box); return panel;
    }
    private void triggerDbOperation(boolean isBackup, String path) {
        new BackgroundTask<String>(controller) {
            protected String doInBackground() { return isBackup ? new BackupDAO().performBackup(path) : new BackupDAO().performRestore(path); }
            protected void onSuccess(String msg) {
                JOptionPane.showMessageDialog(AdminDashboard.this, msg);
                if(!isBackup && msg.contains("Success")) {
                    usersPanel.refreshData(); coursesPanel.refreshData();
                    maintenanceCheck.setSelected(sm.getMaintenanceService().isMaintenanceModeActive());
                    updateMaintenanceVisibility();
                }
            }
        }.executeTask();
    }
    private JPanel createSettingsPanel() {
        JPanel panel = new JPanel(new GridBagLayout()); panel.setOpaque(false);
        JPanel box = new JPanel(new GridLayout(0, 1, 10, 10));
        box.setBackground(new Color(255,255,255,200)); box.setBorder(BorderFactory.createTitledBorder("System Controls"));
        maintenanceCheck = new JCheckBox("Enable Maintenance Mode"); maintenanceCheck.setFont(new Font("SansSerif", Font.BOLD, 14)); maintenanceCheck.setOpaque(false);
        box.add(maintenanceCheck);
        JButton saveBtn = new JButton("Apply");
        saveBtn.addActionListener(e -> {
            new BackgroundTask<MaintenanceService.ServiceResult>(controller) {
                protected MaintenanceService.ServiceResult doInBackground() { return sm.getMaintenanceService().setMaintenanceModeWithTracking(maintenanceCheck.isSelected(), currentUser.getUsername()); }
                protected void onSuccess(MaintenanceService.ServiceResult res) { JOptionPane.showMessageDialog(panel, res.getMessage()); updateMaintenanceVisibility(); }
            }.executeTask();
        });
        box.add(saveBtn); panel.add(box); return panel;
    }
}

class AdminUsersPanel extends JPanel {
    private AppController controller; private ServiceManager sm; private User currentUser;
    private DefaultTableModel sModel, iModel, aModel; private JTable sTable, iTable, aTable;

    public AdminUsersPanel(AppController controller, ServiceManager sm, User currentUser) {
        this.controller = controller; this.sm = sm; this.currentUser = currentUser;
        setOpaque(false); setLayout(new BorderLayout());
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Students", createStudentPanel());
        tabs.addTab("Instructors", createInstructorPanel());
        tabs.addTab("Admins", createAdminPanel());
        add(tabs, BorderLayout.CENTER);
        refreshData();
    }
    public void refreshData() { loadStudents(); loadInstructors(); loadAdmins(); }

    private JPanel createStudentPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10)); p.setOpaque(false);
        sModel = new DefaultTableModel(new String[]{"UID", "Username", "Roll", "Status"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        sTable = new JTable(sModel); UIHelper.styleTable(sTable); p.add(new JScrollPane(sTable), BorderLayout.CENTER);
        JPanel b = new JPanel(); b.setOpaque(false);
        JButton add = new JButton("Add"); JButton del = new JButton("Delete"); JButton unlock = new JButton("Unlock");
        b.add(add); b.add(del); b.add(unlock); p.add(b, BorderLayout.SOUTH);
        add.addActionListener(e -> showAddStudentDialog());
        del.addActionListener(e -> deleteUser(sTable, new StudentDAO()::deleteStudent));
        unlock.addActionListener(e -> unlockUser(sTable));
        return p;
    }
    private JPanel createInstructorPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10)); p.setOpaque(false);
        iModel = new DefaultTableModel(new String[]{"UID", "Username", "Dept", "Status"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        iTable = new JTable(iModel); UIHelper.styleTable(iTable); p.add(new JScrollPane(iTable), BorderLayout.CENTER);
        JPanel b = new JPanel(); b.setOpaque(false);
        JButton add = new JButton("Add"); JButton del = new JButton("Delete"); JButton unlock = new JButton("Unlock");
        b.add(add); b.add(del); b.add(unlock); p.add(b, BorderLayout.SOUTH);
        add.addActionListener(e -> showAddInstructorDialog());
        del.addActionListener(e -> deleteUser(iTable, new InstructorDAO()::deleteInstructor));
        unlock.addActionListener(e -> unlockUser(iTable));
        return p;
    }
    private JPanel createAdminPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10)); p.setOpaque(false);
        aModel = new DefaultTableModel(new String[]{"UID", "Username", "Status"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        aTable = new JTable(aModel); UIHelper.styleTable(aTable); p.add(new JScrollPane(aTable), BorderLayout.CENTER);
        JPanel b = new JPanel(); b.setOpaque(false);
        JButton add = new JButton("Add"); JButton del = new JButton("Delete");
        b.add(add); b.add(del); p.add(b, BorderLayout.SOUTH);
        add.addActionListener(e -> showAddAdminDialog());
        del.addActionListener(e -> deleteUser(aTable, new AdminDAO()::deleteAdmin));
        return p;
    }

    interface DeleteAction { boolean delete(int id); }

    private void deleteUser(JTable t, DeleteAction action) {
        int r = t.getSelectedRow();
        if(r==-1) { JOptionPane.showMessageDialog(this, "Select user"); return; }
        int uid = (int) t.getValueAt(r, 0);
        String uname = (String) t.getValueAt(r, 1);
        if("admin1".equalsIgnoreCase(uname) || uid == currentUser.getUid()) { JOptionPane.showMessageDialog(this, "Cannot delete this user"); return; }
        if(JOptionPane.showConfirmDialog(this, "Delete " + uname + "?", "Confirm", JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) {
            new BackgroundTask<Boolean>(controller) {
                protected Boolean doInBackground() { return action.delete(uid); }
                protected void onSuccess(Boolean b) { refreshData(); }
            }.executeTask();
        }
    }

    private void unlockUser(JTable t) {
        int r = t.getSelectedRow();
        if(r==-1) return;
        int uid = (int) t.getValueAt(r, 0);
        new BackgroundTask<AuthService.ServiceResult>(controller) {
            protected AuthService.ServiceResult doInBackground() { return sm.getAuthService().unlockUser(uid); }
            protected void onSuccess(AuthService.ServiceResult res) { JOptionPane.showMessageDialog(AdminUsersPanel.this, res.getMessage()); refreshData(); }
        }.executeTask();
    }

    private void loadStudents() {
        new BackgroundTask<List<Student>>(controller) {
            protected List<Student> doInBackground() { return new StudentDAO().getAllStudents(); }
            protected void onSuccess(List<Student> l) {
                sModel.setRowCount(0);
                for(Student s : l) sModel.addRow(new Object[]{s.getUid(), s.getUsername(), s.getRoll(), getStatusText(s.getStatus())});
            }
        }.executeTask();
    }
    private void loadInstructors() {
        new BackgroundTask<List<Instructor>>(controller) {
            protected List<Instructor> doInBackground() { return new InstructorDAO().getAllInstructors(); }
            protected void onSuccess(List<Instructor> l) {
                iModel.setRowCount(0);
                for(Instructor i : l) iModel.addRow(new Object[]{i.getUid(), i.getUsername(), i.getDepartment(), getStatusText(i.getStatus())});
            }
        }.executeTask();
    }
    private void loadAdmins() {
        new BackgroundTask<List<Admin>>(controller) {
            protected List<Admin> doInBackground() { return new AdminDAO().getAllAdmins(); }
            protected void onSuccess(List<Admin> l) {
                aModel.setRowCount(0);
                for(Admin a : l) aModel.addRow(new Object[]{a.getUid(), a.getUsername(), getStatusText(a.getStatus())});
            }
        }.executeTask();
    }
    private String getStatusText(int s) { return s==0?"Active" : (s==1?"Suspended":"LOCKED"); }

    private void showAddStudentDialog() {
        JDialog d = new JDialog(controller.getFrame(), "Add Student", true); d.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints(); g.insets=new Insets(5,5,5,5); g.fill=GridBagConstraints.HORIZONTAL;
        JTextField n=new JTextField(15); JPasswordField p=new JPasswordField(15); JTextField r=new JTextField(15); JTextField pr=new JTextField(15); JTextField y=new JTextField(15);
        int row=0;
        addF(d, "User:", n, g, row++); addF(d, "Pass:", p, g, row++); addF(d, "Roll:", r, g, row++); addF(d, "Prog:", pr, g, row++); addF(d, "Year:", y, g, row++);
        JButton b = new JButton("Add"); g.gridy=row; d.add(b, g);
        b.addActionListener(e -> {
            if(n.getText().isEmpty() || r.getText().isEmpty()) { JOptionPane.showMessageDialog(d, "Missing fields"); return; }
            try { int yv = Integer.parseInt(y.getText().trim()); if(yv<0) throw new Exception(); } catch(Exception ex) { JOptionPane.showMessageDialog(d, "Invalid Year"); return; }
            new BackgroundTask<AuthService.RegistrationResult>(controller) {
                protected AuthService.RegistrationResult doInBackground() { return sm.getAuthService().registerStudent(n.getText(), new String(p.getPassword()), r.getText(), pr.getText(), y.getText()); }
                protected void onSuccess(AuthService.RegistrationResult res) { JOptionPane.showMessageDialog(d, res.getMessage()); if(res.isSuccess()) { d.dispose(); refreshData(); } }
            }.executeTask();
        });
        d.pack(); d.setLocationRelativeTo(null); d.setVisible(true);
    }

    private void showAddInstructorDialog() {
        JDialog d = new JDialog(controller.getFrame(), "Add Instructor", true); d.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints(); g.insets=new Insets(5,5,5,5); g.fill=GridBagConstraints.HORIZONTAL;
        JTextField n=new JTextField(15); JPasswordField p=new JPasswordField(15); JTextField dept=new JTextField(15);
        int row=0;
        addF(d, "User:", n, g, row++); addF(d, "Pass:", p, g, row++); addF(d, "Dept:", dept, g, row++);
        JButton b = new JButton("Add"); g.gridy=row; d.add(b, g);
        b.addActionListener(e -> {
            if(n.getText().isEmpty()) return;
            new BackgroundTask<AuthService.RegistrationResult>(controller) {
                protected AuthService.RegistrationResult doInBackground() { return sm.getAuthService().registerInstructor(n.getText(), new String(p.getPassword()), dept.getText()); }
                protected void onSuccess(AuthService.RegistrationResult res) { JOptionPane.showMessageDialog(d, res.getMessage()); if(res.isSuccess()) { d.dispose(); refreshData(); } }
            }.executeTask();
        });
        d.pack(); d.setLocationRelativeTo(null); d.setVisible(true);
    }

    private void showAddAdminDialog() {
        JDialog d = new JDialog(controller.getFrame(), "Add Admin", true); d.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints(); g.insets=new Insets(5,5,5,5); g.fill=GridBagConstraints.HORIZONTAL;
        JTextField n=new JTextField(15); JPasswordField p=new JPasswordField(15);
        int row=0;
        addF(d, "User:", n, g, row++); addF(d, "Pass:", p, g, row++);
        JButton b = new JButton("Add"); g.gridy=row; d.add(b, g);
        b.addActionListener(e -> {
            new BackgroundTask<AuthService.RegistrationResult>(controller) {
                protected AuthService.RegistrationResult doInBackground() { return sm.getAuthService().registerAdmin(n.getText(), new String(p.getPassword())); }
                protected void onSuccess(AuthService.RegistrationResult res) { JOptionPane.showMessageDialog(d, res.getMessage()); if(res.isSuccess()) { d.dispose(); refreshData(); } }
            }.executeTask();
        });
        d.pack(); d.setLocationRelativeTo(null); d.setVisible(true);
    }

    private void addF(JDialog d, String l, JComponent f, GridBagConstraints g, int y) { g.gridx=0; g.gridy=y; d.add(new JLabel(l), g); g.gridx=1; d.add(f, g); }
}

class AdminCoursesPanel extends JPanel {
    private AppController controller; private ServiceManager sm; private User currentUser;
    private DefaultTableModel model; private JTable table;

    public AdminCoursesPanel(AppController controller, ServiceManager sm, User currentUser) {
        this.controller = controller; this.sm = sm; this.currentUser = currentUser;
        setOpaque(false); setLayout(new BorderLayout(10, 10));
        JButton addBtn = new JButton("+ Create"); JButton editBtn = new JButton("Edit"); JButton refBtn = new JButton("Refresh");
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setOpaque(false);
        top.add(addBtn); top.add(editBtn); top.add(refBtn); add(top, BorderLayout.NORTH);
        model = new DefaultTableModel(new String[]{"ID", "Code", "Name", "Credits", "Sec", "Instructor", "Seats", "Desc"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        table = new JTable(model); UIHelper.styleTable(table); add(new JScrollPane(table), BorderLayout.CENTER);
        refBtn.addActionListener(e -> refreshData());
        addBtn.addActionListener(e -> {
            CourseCreationDialog d = new CourseCreationDialog(controller.getFrame(), sm, currentUser, null);
            d.addWindowListener(new WindowAdapter() { public void windowClosed(WindowEvent e) { refreshData(); }});
            d.setVisible(true);
        });
        editBtn.addActionListener(e -> editSelected());
        refreshData();
    }
    public void refreshData() {
        new BackgroundTask<List<Course>>(controller) {
            protected List<Course> doInBackground() { return sm.getCourseService().getAllCourses(); }
            protected void onSuccess(List<Course> courses) {
                model.setRowCount(0); UserDAO uDao = new UserDAO();
                for(Course c : courses) {
                    User inst = uDao.getCompleteUserById(c.getInstructorID());
                    model.addRow(new Object[]{c.getCid(), c.getCode(), c.getName(), c.getCredits(), c.getSection(), (inst!=null?inst.getUsername():"ID:"+c.getInstructorID()), c.getSeats(), c.getDescription()});
                }
            }
        }.executeTask();
    }
    private void editSelected() {
        int row = table.getSelectedRow();
        if (row == -1) return;
        int id = (int) table.getValueAt(row, 0);
        new BackgroundTask<Course>(controller) {
            protected Course doInBackground() { return new CourseDAO().getCourseById(id); }
            protected void onSuccess(Course c) {
                if(c != null) {
                    CourseCreationDialog dlg = new CourseCreationDialog(controller.getFrame(), sm, currentUser, c);
                    dlg.addWindowListener(new WindowAdapter() { public void windowClosed(WindowEvent e) { refreshData(); }});
                    dlg.setVisible(true);
                }
            }
        }.executeTask();
    }
}

class CourseCreationDialog extends JDialog {
    private ServiceManager sm; private User currentUser; private Course existingCourse;
    JTextField codeF, nameF, creditsF, descF, seatsF, secF, dropDateF;
    JComboBox<InstructorItem> instBox; DefaultTableModel timingModel, compModel;
    List<CourseData.Timings> timingsList = new ArrayList<>(); List<CourseData.Component> compList = new ArrayList<>();
    class InstructorItem { int id; String name; InstructorItem(int id, String name) { this.id=id; this.name=name; } public String toString() { return name; } }

    public CourseCreationDialog(Frame owner, ServiceManager sm, User currentUser, Course existingCourse) {
        super(owner, existingCourse == null ? "Create Course" : "Edit Course", true);
        this.sm = sm; this.currentUser = currentUser; this.existingCourse = existingCourse;
        setSize(950, 750); setLocationRelativeTo(owner); setLayout(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridLayout(5, 4, 10, 10)); form.setBorder(new TitledBorder("Details"));
        codeF = new JTextField(); nameF = new JTextField(); creditsF = new JTextField(); descF = new JTextField();
        seatsF = new JTextField(); secF = new JTextField(); dropDateF = new JTextField(); instBox = new JComboBox<>();
        loadInstructors();
        form.add(new JLabel("Code:")); form.add(codeF); form.add(new JLabel("Name:")); form.add(nameF);
        form.add(new JLabel("Credits:")); form.add(creditsF); form.add(new JLabel("Desc:")); form.add(descF);
        form.add(new JLabel("Seats:")); form.add(seatsF); form.add(new JLabel("Sec:")); form.add(secF);
        form.add(new JLabel("Instructor:")); form.add(instBox); form.add(new JLabel("Drop Deadline:")); form.add(dropDateF);
        add(form, BorderLayout.NORTH);

        JPanel tables = new JPanel(new GridLayout(1, 2, 10, 10));
        JPanel tP = new JPanel(new BorderLayout()); tP.setBorder(new TitledBorder("Timings"));
        timingModel = new DefaultTableModel(new String[]{"Day", "Time", "Dur"}, 0); JTable tT = new JTable(timingModel); UIHelper.styleTable(tT);
        tP.add(new JScrollPane(tT), BorderLayout.CENTER);
        JButton addT = new JButton("Add"); addT.addActionListener(e -> addTiming());
        JPanel tB = new JPanel(); tB.add(addT);
        if(existingCourse!=null) { JButton cT = new JButton("Clear"); cT.addActionListener(e->{timingsList.clear(); timingModel.setRowCount(0);}); tB.add(cT); }
        tP.add(tB, BorderLayout.SOUTH); tables.add(tP);

        JPanel cP = new JPanel(new BorderLayout()); cP.setBorder(new TitledBorder("Components"));
        compModel = new DefaultTableModel(new String[]{"Name", "Max", "Weight"}, 0); JTable cT = new JTable(compModel); UIHelper.styleTable(cT);
        cP.add(new JScrollPane(cT), BorderLayout.CENTER);
        JButton addC = new JButton("Add"); addC.addActionListener(e -> addComponent());
        JPanel cB = new JPanel(); cB.add(addC);
        if(existingCourse!=null) { JButton cC = new JButton("Clear"); cC.addActionListener(e->{compList.clear(); compModel.setRowCount(0);}); cB.add(cC); }
        cP.add(cB, BorderLayout.SOUTH); tables.add(cP);
        add(tables, BorderLayout.CENTER);

        JButton save = new JButton("SAVE"); save.setBackground(new Color(0, 123, 255)); save.setForeground(Color.WHITE);
        save.addActionListener(e -> saveCourse()); add(save, BorderLayout.SOUTH);

        if(existingCourse != null) prefillData();
    }

    private void loadInstructors() {
        try {
            List<Instructor> insts = new InstructorDAO().getAllInstructors();
            for(Instructor i : insts) instBox.addItem(new InstructorItem(i.getUid(), i.getUsername()));
        } catch(Exception e) {}
    }

    private void prefillData() {
        codeF.setText(existingCourse.getCode()); nameF.setText(existingCourse.getName()); creditsF.setText(String.valueOf(existingCourse.getCredits()));
        String raw = existingCourse.getDescription();
        descF.setText(CourseUtil.getCleanDescription(raw));
        LocalDate dl = CourseUtil.getDropDeadline(raw); if(dl!=null) dropDateF.setText(dl.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
        seatsF.setText(String.valueOf(existingCourse.getSeats())); secF.setText(existingCourse.getSection());
        for(int i=0; i<instBox.getItemCount(); i++) if(instBox.getItemAt(i).id == existingCourse.getInstructorID()) instBox.setSelectedIndex(i);
        timingsList.addAll(existingCourse.getTimings());
        for(CourseData.Timings t : timingsList) timingModel.addRow(new Object[]{t.getDay(), t.getStartTime(), t.getDuration().toMinutes()});
        List<CourseData.Component> visible = existingCourse.getComponents().stream().filter(c -> !c.getName().equals(CourseUtil.FINAL_COMP_NAME)).collect(Collectors.toList());
        compList.addAll(visible);
        for(CourseData.Component c : compList) compModel.addRow(new Object[]{c.getName(), c.getMaxMarks(), c.getWeightage()});
    }

    private void addTiming() {
        JDialog d = new JDialog(this, "Add Timing", true); d.setLayout(new GridBagLayout()); GridBagConstraints g=new GridBagConstraints(); g.insets=new Insets(5,5,5,5);
        JComboBox<Constants.DayOfWeek> db = new JComboBox<>(Constants.DayOfWeek.values());
        String[] h=new String[24]; for(int i=0;i<24;i++) h[i]=String.format("%02d",i); JComboBox<String> hb=new JComboBox<>(h);
        String[] m={"00","15","30","45"}; JComboBox<String> mb=new JComboBox<>(m);
        JTextField dur=new JTextField("90",5);
        g.gridx=0; g.gridy=0; d.add(new JLabel("Day:"),g); g.gridx=1; d.add(db,g);
        g.gridx=0; g.gridy=1; d.add(new JLabel("Time:"),g); JPanel tp=new JPanel(); tp.add(hb); tp.add(mb); g.gridx=1; d.add(tp,g);
        g.gridx=0; g.gridy=2; d.add(new JLabel("Dur:"),g); g.gridx=1; d.add(dur,g);
        JButton ok=new JButton("OK"); g.gridy=3; d.add(ok,g);
        ok.addActionListener(e->{
            try {
                timingsList.add(new CourseData.Timings((Constants.DayOfWeek)db.getSelectedItem(), LocalTime.of(Integer.parseInt((String)hb.getSelectedItem()), Integer.parseInt((String)mb.getSelectedItem())), Duration.ofMinutes(Long.parseLong(dur.getText()))));
                timingModel.addRow(new Object[]{db.getSelectedItem(), hb.getSelectedItem()+":"+mb.getSelectedItem(), dur.getText()}); d.dispose();
            } catch(Exception ex){}
        });
        d.pack(); d.setLocationRelativeTo(this); d.setVisible(true);
    }

    private void addComponent() {
        String n = JOptionPane.showInputDialog(this, "Name:"); String m = JOptionPane.showInputDialog(this, "Max:"); String w = JOptionPane.showInputDialog(this, "Weight:");
        if(n!=null && m!=null && w!=null) {
            try {
                compList.add(new CourseData.Component(n, Float.parseFloat(m), Float.parseFloat(w)));
                compModel.addRow(new Object[]{n, m, w});
            } catch(Exception e){}
        }
    }

    private void saveCourse() {
        try {
            int cr = Integer.parseInt(creditsF.getText()); int st = Integer.parseInt(seatsF.getText());
            InstructorItem ii = (InstructorItem) instBox.getSelectedItem(); if(ii==null) return;
            String desc = CourseUtil.appendDeadline(descF.getText(), dropDateF.getText());
            if(!dropDateF.getText().trim().isEmpty() && !CourseUtil.isValidDate(dropDateF.getText().trim())) { JOptionPane.showMessageDialog(this, "Invalid Date"); return; }

            double sum=0; for(CourseData.Component c:compList) sum+=c.getWeightage();
            if(Math.abs(sum-100.0)>0.01) { JOptionPane.showMessageDialog(this, "Weight != 100%"); return; }

            if(existingCourse == null) {
                CourseService.CourseCreationResult res = sm.getCourseService().createCourse(codeF.getText(), nameF.getText(), desc, cr, ii.id, secF.getText(), st, timingsList, currentUser);
                if(res.isSuccess()) {
                    for(CourseData.Component c:compList) sm.getCourseService().addComponent(res.getCourseId(), c.getName(), c.getMaxMarks(), c.getWeightage(), currentUser);
                    dispose();
                }
            } else {
                if(JOptionPane.showConfirmDialog(this, "Reset grades?", "Warn", JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
                existingCourse.setCode(codeF.getText()); existingCourse.setName(nameF.getText()); existingCourse.setDescription(desc);
                existingCourse.setCredits(cr); existingCourse.setSeats(st); existingCourse.setSection(secF.getText()); existingCourse.setInstructorID(ii.id);
                CourseDAO cd = new CourseDAO();
                if(cd.updateCourse(existingCourse)) {
                    cd.deleteCourseTimings(existingCourse.getCid()); for(CourseData.Timings t:timingsList) cd.addCourseTiming(existingCourse.getCid(), t);
                    ComponentDAO cmd = new ComponentDAO();
                    for(CourseData.Component c:cmd.getComponentsByCourse(existingCourse.getCid())) cmd.deleteComponent(c.getId());
                    for(CourseData.Component c:compList) cmd.addComponent(existingCourse.getCid(), c);
                    dispose();
                }
            }
        } catch(Exception e) { JOptionPane.showMessageDialog(this, "Error: "+e.getMessage()); }
    }
}