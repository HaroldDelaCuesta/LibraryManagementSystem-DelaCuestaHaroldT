package internalpage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;

public class StudentRequest extends JInternalFrame {

    private JComboBox<String> bookDropdown;
    private JTextField txtSearch; // NEW: The search bar
    private ArrayList<String> allBooks = new ArrayList<>(); // Stores all books for filtering

    public StudentRequest() {
        setTitle("Request a Book");
        setLayout(new BorderLayout(20, 20));
        getContentPane().setBackground(new Color(245, 247, 250));
        setBorder(new EmptyBorder(40, 60, 40, 60));

        // --- Header Section ---
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        
        JLabel title = new JLabel("Book Borrowing Request");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(new Color(44, 62, 80));
        
        JLabel subtitle = new JLabel("Search and select a book to submit your request.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(new Color(127, 140, 141));
        
        headerPanel.add(title, BorderLayout.NORTH);
        headerPanel.add(subtitle, BorderLayout.SOUTH);
        add(headerPanel, BorderLayout.NORTH);

        // --- Form Section ---
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(30, 30, 30, 30)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        // Search Label & TextField
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("SEARCH KEYWORD:"), gbc);
        
        gbc.gridy = 1;
        txtSearch = new JTextField();
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtSearch.setPreferredSize(new Dimension(0, 35));
        formPanel.add(txtSearch, gbc);

        // Dropdown Label
        gbc.gridy = 2;
        formPanel.add(new JLabel("AVAILABLE BOOK TITLES:"), gbc);

        // Dropdown
        gbc.gridy = 3;
        bookDropdown = new JComboBox<>();
        bookDropdown.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        bookDropdown.setPreferredSize(new Dimension(0, 40));
        loadAvailableBooks(); 
        formPanel.add(bookDropdown, gbc);

        // Request Button
        gbc.gridy = 4; gbc.insets = new Insets(30, 10, 10, 10);
        JButton btnRequest = new JButton("SUBMIT BORROW REQUEST");
        btnRequest.setBackground(new Color(41, 128, 185));
        btnRequest.setForeground(Color.WHITE);
        btnRequest.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnRequest.setPreferredSize(new Dimension(0, 45));
        formPanel.add(btnRequest, gbc);

        add(formPanel, BorderLayout.CENTER);

        // --- SEARCH LOGIC: Filter as you type ---
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
    public void insertUpdate(DocumentEvent e) { filter(); }
    public void removeUpdate(DocumentEvent e) { filter(); }
    public void changedUpdate(DocumentEvent e) { filter(); }

    private void filter() {
        // Run this in a SwingUtilities block to avoid "Mutation" errors while typing
        SwingUtilities.invokeLater(() -> {
            String keyword = txtSearch.getText().trim().toLowerCase();
            
            // Temporarily remove action listeners to prevent trigger loops
            Object selectedItem = bookDropdown.getSelectedItem();
            bookDropdown.removeAllItems();

            boolean foundMatch = false;
            for (String book : allBooks) {
                if (book.toLowerCase().contains(keyword)) {
                    bookDropdown.addItem(book);
                    foundMatch = true;
                }
            }

            // If we found results, show the popup so the user sees the filtered list
            if (keyword.length() > 0 && foundMatch) {
                bookDropdown.setPopupVisible(true);
            } else if (keyword.length() == 0) {
                bookDropdown.setPopupVisible(false);
            }
        });
    }
});

        // --- REQUEST LOGIC ---
        btnRequest.addActionListener(e -> {
            String selectedTitle = (String) bookDropdown.getSelectedItem();
            if (selectedTitle != null) {
                processRequest(selectedTitle);
            } else {
                JOptionPane.showMessageDialog(this, "Please select a book.");
            }
        });
    }

    private void loadAvailableBooks() {
        allBooks.clear();
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery("SELECT title FROM book_details WHERE quantity > 0 ORDER BY title ASC");
            while (rs.next()) {
                String title = rs.getString("title");
                allBooks.add(title);
                bookDropdown.addItem(title);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void processRequest(String title) {
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
            PreparedStatement getID = con.prepareStatement("SELECT book_id FROM book_details WHERE title = ?");
            getID.setString(1, title);
            ResultSet rs = getID.executeQuery();

            if (rs.next()) {
                int bId = rs.getInt("book_id");
                String sql = "INSERT INTO issue_book_details(book_id, student_id, issue_date, due_date, status) VALUES (?, ?, ?, ?, 'pending_approval')";
                PreparedStatement pst = con.prepareStatement(sql);
                pst.setInt(1, bId);
                pst.setInt(2, CONFIG.UserSession.getUserId());
                pst.setString(3, LocalDate.now().toString());
                pst.setString(4, LocalDate.now().plusDays(7).toString());
                
                if (pst.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Request Recorded Successfully!");
                }
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }
}