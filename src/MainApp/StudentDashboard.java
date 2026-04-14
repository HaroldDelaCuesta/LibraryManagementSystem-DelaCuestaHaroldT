package MainApp;

import internalpage.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class StudentDashboard extends JFrame {

    private JPanel sidebar;
    private JDesktopPane jDesktopPane1;

    public StudentDashboard() {
        // --- Main Window Setup ---
        setTitle("Student Portal - Library Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        sidebar = new JPanel();
        sidebar.setBackground(new Color(28, 40, 51)); // Match background
        sidebar.setPreferredSize(new Dimension(260, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        
        // This EmptyBorder(Top, Left, Bottom, Right) adds padding around the buttons
        sidebar.setBorder(new EmptyBorder(20, 0, 20, 0));

        // Sidebar Branding/Logo
        JLabel logo = new JLabel("STUDENT PORTAL");
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setBorder(new EmptyBorder(0, 0, 30, 0));
        sidebar.add(logo);

        // Navigation Buttons
        sidebar.add(createNavButton("Home", "home"));
        sidebar.add(createNavButton("Request a Book", "request"));
        sidebar.add(createNavButton("My Borrow History", "history"));
        sidebar.add(createNavButton("My Profile", "profile"));

        sidebar.add(Box.createVerticalGlue()); // Push Logout to bottom

        // Logout Button Logic
        JButton btnLogout = createNavButton("Logout", "logout");
        btnLogout.addActionListener(e -> {
            new LibraryLogin().setVisible(true);
            this.dispose();
        });
        sidebar.add(btnLogout);

        // --- 2. THE HEADER (White Bar) ---
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 60));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 220, 220)));

        JLabel welcomeLabel = new JLabel("  Welcome back, " + CONFIG.UserSession.getUsername() + "!");
        welcomeLabel.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 16));
        header.add(welcomeLabel, BorderLayout.WEST);

        // --- 3. THE MAIN VIEWPORT (DesktopPane) ---
        jDesktopPane1 = new JDesktopPane();
        jDesktopPane1.setBackground(new Color(245, 247, 250));

        // --- ASSEMBLY ---
        add(sidebar, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);
        add(jDesktopPane1, BorderLayout.CENTER);

        // Load Home Page by Default
        handleNavClick("home");
    }

    // --- NAVIGATION BRAIN ---
    private void handleNavClick(String action) {
        JInternalFrame frameToLoad = null;

        switch (action) {
            case "home": 
                frameToLoad = new dashabord(); // Reuse generic dashboard or create StudentHome
                break;
            case "request": 
                frameToLoad = new StudentRequest(); 
                break;
            case "history": 
                frameToLoad = new vewrecs(); // This will show all, but you can filter this later
                break;
            case "profile": 
                frameToLoad = new UserProfile(); 
                break;
        }

        if (frameToLoad != null) {
            jDesktopPane1.removeAll();
            jDesktopPane1.add(frameToLoad).setVisible(true);
            try {
                frameToLoad.setMaximum(true); // Fill the desktop pane
                frameToLoad.setBorder(null);   // Clean look
            } catch (Exception e) { e.printStackTrace(); }
            jDesktopPane1.repaint();
            jDesktopPane1.revalidate();
        }
    }

    // --- UPDATED BUTTON STYLING (MATCHES LIBRARIAN/ADMIN) ---
    private JButton createNavButton(String text, String action) {
        JButton btn = new JButton(text);
        
        // 1. MATCHING SIZE: Set height to 45 and allow it to fill sidebar width
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        btn.setPreferredSize(new Dimension(Integer.MAX_VALUE, 45));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // 2. MATCHING FONTS & COLORS
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        btn.setForeground(new Color(200, 200, 200)); // Off-white/Gray text
        btn.setBackground(new Color(28, 40, 51));    // Midnight Navy background
        
        // 3. REMOVE DEFAULT BORDERS (Modern Flat Look)
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(true);
        btn.setHorizontalAlignment(SwingConstants.LEFT); // Keep text aligned to icons
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // 4. THE HOVER LOGIC (Matches Admin Blue)
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                // This is the bright "Action Blue" from your Login Page
                btn.setBackground(new Color(41, 128, 185)); 
                btn.setForeground(Color.WHITE);
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                // Back to the deep Navy
                btn.setBackground(new Color(28, 40, 51)); 
                btn.setForeground(new Color(200, 200, 200));
            }
        });

        // Click Logic
        btn.addActionListener(e -> {
            if (!action.equals("logout")) {
                handleNavClick(action);
            }
        });

        return btn;
    }

    public static void main(String[] args) {
        // Run this to test the student dashboard directly
        SwingUtilities.invokeLater(() -> new StudentDashboard().setVisible(true));
    }
}