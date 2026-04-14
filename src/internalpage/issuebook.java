package internalpage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class issuebook extends JInternalFrame {

    private JTable issueTable;
    private DefaultTableModel tableModel;
    private JTextField txtBookId, txtStudentId;
    private int selectedTransactionId = -1; // -1 means "New Issue", anything else is "Approval"

    public issuebook() {
        setLayout(new BorderLayout(20, 20));
        getContentPane().setBackground(new Color(245, 247, 250));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Library Circulation Desk");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        titleLabel.setForeground(new Color(44, 62, 80));
        add(titleLabel, BorderLayout.NORTH);

        // --- LEFT SIDE: The Action Form ---
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
            new EmptyBorder(20, 20, 20, 20)
        ));
        formPanel.setPreferredSize(new Dimension(350, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        gbc.gridx = 0; gbc.gridy = 0; formPanel.add(new JLabel("Book ID (Internal):"), gbc);
        gbc.gridy = 1; txtBookId = new JTextField(); formPanel.add(txtBookId, gbc);

        gbc.gridy = 2; formPanel.add(new JLabel("Student ID (User ID):"), gbc);
        gbc.gridy = 3; txtStudentId = new JTextField(); formPanel.add(txtStudentId, gbc);

        // --- MAIN ACTION BUTTON ---
        gbc.gridy = 4; gbc.insets = new Insets(25, 10, 5, 10);
        JButton btnProcess = new JButton("PROCESS TRANSACTION");
        btnProcess.setBackground(new Color(41, 128, 185)); // Primary Blue
        btnProcess.setForeground(Color.WHITE);
        btnProcess.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnProcess.setPreferredSize(new Dimension(0, 45));
        formPanel.add(btnProcess, gbc);

        // --- RESET/NEW BUTTON ---
        gbc.gridy = 5; gbc.insets = new Insets(5, 10, 5, 10);
        JButton btnClear = new JButton("NEW / CLEAR FORM");
        btnClear.setBackground(new Color(149, 165, 166));
        btnClear.setForeground(Color.WHITE);
        formPanel.add(btnClear, gbc);

        // --- DELETE/REJECT BUTTON ---
        gbc.gridy = 6;
        JButton btnReject = new JButton("REJECT / DELETE REQUEST");
        btnReject.setBackground(new Color(231, 76, 60));
        btnReject.setForeground(Color.WHITE);
        formPanel.add(btnReject, gbc);

        // --- RIGHT SIDE: Live Table ---
        JPanel tablePanel = new JPanel(new BorderLayout(0, 10));
        tablePanel.setOpaque(false);
        
        String[] columns = {"ID", "Book Title", "Student", "Status", "BID", "SID"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } 
        };
        
        issueTable = new JTable(tableModel);
        issueTable.setRowHeight(30);
        // Hide technical ID columns
        issueTable.removeColumn(issueTable.getColumnModel().getColumn(5));
        issueTable.removeColumn(issueTable.getColumnModel().getColumn(4));
        
        tablePanel.add(new JScrollPane(issueTable), BorderLayout.CENTER);

        add(formPanel, BorderLayout.WEST);
        add(tablePanel, BorderLayout.CENTER);

        loadIssuedBooks();

        // --- TABLE CLICK LOGIC ---
        issueTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int row = issueTable.getSelectedRow();
                if (row != -1) {
                    selectedTransactionId = (int) tableModel.getValueAt(row, 0);
                    txtBookId.setText(tableModel.getValueAt(row, 4).toString());
                    txtStudentId.setText(tableModel.getValueAt(row, 5).toString());
                    btnProcess.setText("APPROVE SELECTED");
                    btnProcess.setBackground(new Color(39, 174, 96)); // Change to Green
                }
            }
        });

        // --- RESET LOGIC ---
        btnClear.addActionListener(e -> {
            selectedTransactionId = -1;
            txtBookId.setText("");
            txtStudentId.setText("");
            btnProcess.setText("ISSUE NEW BOOK");
            btnProcess.setBackground(new Color(41, 128, 185));
        });

        // --- MAIN PROCESS LOGIC (APPROVE OR ISSUE) ---
        btnProcess.addActionListener(e -> {
            String bId = txtBookId.getText().trim();
            String sId = txtStudentId.getText().trim();

            if (bId.isEmpty() || sId.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please provide Book and Student IDs.");
                return;
            }

            if (selectedTransactionId == -1) {
                // PATH A: NEW ISSUE (INSERT)
                createNewIssue(Integer.parseInt(bId), Integer.parseInt(sId));
            } else {
                // PATH B: APPROVAL (UPDATE)
                approveExistingRequest(selectedTransactionId, Integer.parseInt(bId));
            }
        });

        // REJECT ACTION
        btnReject.addActionListener(e -> {
            if (selectedTransactionId == -1) return;
            try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
                PreparedStatement pst = con.prepareStatement("DELETE FROM issue_book_details WHERE id = ?");
                pst.setInt(1, selectedTransactionId);
                pst.executeUpdate();
                JOptionPane.showMessageDialog(this, "Request Removed.");
                loadIssuedBooks();
                btnClear.doClick();
            } catch (Exception ex) { ex.printStackTrace(); }
        });
    }

    private void createNewIssue(int bookId, int studentId) {
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
            // Validation: Check stock
            PreparedStatement st = con.prepareStatement("SELECT quantity FROM book_details WHERE book_id = ?");
            st.setInt(1, bookId);
            ResultSet rs = st.executeQuery();
            if (rs.next() && rs.getInt("quantity") > 0) {
                // Perform Insert
                PreparedStatement ins = con.prepareStatement("INSERT INTO issue_book_details(book_id, student_id, issue_date, due_date, status) VALUES (?, ?, ?, ?, 'pending')");
                ins.setInt(1, bookId);
                ins.setInt(2, studentId);
                ins.setString(3, LocalDate.now().toString());
                ins.setString(4, LocalDate.now().plusDays(7).toString());
                ins.executeUpdate();

                // Update Stock
                PreparedStatement upd = con.prepareStatement("UPDATE book_details SET quantity = quantity - 1 WHERE book_id = ?");
                upd.setInt(1, bookId);
                upd.executeUpdate();

                JOptionPane.showMessageDialog(this, "New Book Issued!");
                loadIssuedBooks();
            } else {
                JOptionPane.showMessageDialog(this, "Out of stock or invalid Book ID.");
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void approveExistingRequest(int transId, int bookId) {
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
            // Update existing record from pending_approval to pending
            PreparedStatement pst = con.prepareStatement("UPDATE issue_book_details SET status = 'pending' WHERE id = ?");
            pst.setInt(1, transId);
            pst.executeUpdate();

            // Update Stock
            PreparedStatement upd = con.prepareStatement("UPDATE book_details SET quantity = quantity - 1 WHERE book_id = ?");
            upd.setInt(1, bookId);
            upd.executeUpdate();

            JOptionPane.showMessageDialog(this, "Request Approved!");
            loadIssuedBooks();
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void loadIssuedBooks() {
        tableModel.setRowCount(0);
        String sql = "SELECT i.id, b.title, u.username, i.status, i.book_id, i.student_id " +
                     "FROM issue_book_details i " +
                     "JOIN book_details b ON i.book_id = b.book_id " +
                     "JOIN user u ON i.student_id = u.user_id " +
                     "WHERE i.status != 'returned' ORDER BY i.status DESC";
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db");
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("id"), rs.getString("title"), rs.getString("username"),
                    rs.getString("status").toUpperCase(), rs.getInt("book_id"), rs.getInt("student_id")
                });
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}