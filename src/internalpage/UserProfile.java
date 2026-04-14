package internalpage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.nio.file.*;
import java.sql.*;
import org.mindrot.jbcrypt.BCrypt;

public class UserProfile extends JInternalFrame {

    private JLabel avatar;
    private JPasswordField txtNewPass;

    public UserProfile() {
        // --- Setup Internal Frame ---
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);
        setBorder(null);

        // --- Header / Avatar Section ---
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setBackground(new Color(41, 128, 185));
        headerPanel.setPreferredSize(new Dimension(0, 250));
        headerPanel.setBorder(new EmptyBorder(20, 0, 0, 0));

        // Fix the rectangle: Set label to non-opaque
        avatar = new JLabel();
        avatar.setPreferredSize(new Dimension(120, 120));
        avatar.setMaximumSize(new Dimension(120, 120));
        avatar.setAlignmentX(Component.CENTER_ALIGNMENT);
        avatar.setHorizontalAlignment(JLabel.CENTER);
        avatar.setOpaque(false); 
        
        displayImage(); // Load the profile picture from DB

        JButton btnBrowse = new JButton("Change Photo");
        btnBrowse.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnBrowse.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel nameLabel = new JLabel(CONFIG.UserSession.getUsername().toUpperCase());
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        headerPanel.add(avatar);
        headerPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        headerPanel.add(btnBrowse);
        headerPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        headerPanel.add(nameLabel);

        // --- Details Section ---
        JPanel detailsPanel = new JPanel(new GridBagLayout());
        detailsPanel.setBackground(Color.WHITE);
        detailsPanel.setBorder(new EmptyBorder(20, 50, 20, 50));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addInfoRow(detailsPanel, gbc, 0, "System Role:", CONFIG.UserSession.getRole());
        addInfoRow(detailsPanel, gbc, 1, "Email Address:", CONFIG.UserSession.getEmail());
        addInfoRow(detailsPanel, gbc, 2, "Contact Number:", CONFIG.UserSession.getContact());

        // Password Section
        gbc.gridy = 3; gbc.gridwidth = 2; 
        gbc.insets = new Insets(20, 0, 20, 0);
        detailsPanel.add(new JSeparator(), gbc);

        gbc.gridwidth = 1; gbc.insets = new Insets(5, 10, 5, 10);
        gbc.gridy = 4; gbc.gridx = 0; detailsPanel.add(new JLabel("New Password:"), gbc);
        gbc.gridx = 1; txtNewPass = new JPasswordField(); detailsPanel.add(txtNewPass, gbc);

        gbc.gridy = 5; gbc.gridx = 1;
        JButton btnUpdate = new JButton("UPDATE PASSWORD");
        btnUpdate.setBackground(new Color(41, 128, 185));
        btnUpdate.setForeground(Color.WHITE);
        btnUpdate.setFont(new Font("Segoe UI", Font.BOLD, 12));
        detailsPanel.add(btnUpdate, gbc);

        add(headerPanel, BorderLayout.NORTH);
        add(detailsPanel, BorderLayout.CENTER);

        // --- Action: Update Photo ---
        btnBrowse.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File selectedFile = fileChooser.getSelectedFile();
                try {
                    // Create permanent project path
                    String fileName = "user_" + CONFIG.UserSession.getUserId() + "_" + System.currentTimeMillis() + ".png";
                    String destPath = "src/images/" + fileName;
                    
                    // Physical Copy
                    Files.copy(selectedFile.toPath(), Paths.get(destPath), StandardCopyOption.REPLACE_EXISTING);
                    
                    // Database Save
                    updateImagePathInDb(destPath);
                    displayImage();
                    JOptionPane.showMessageDialog(this, "Profile Photo Updated!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
                }
            }
        });

        // --- Action: Update Password ---
        btnUpdate.addActionListener(e -> {
            String newPass = new String(txtNewPass.getPassword());
            if (newPass.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter a new password.");
                return;
            }

            try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
                String hashed = BCrypt.hashpw(newPass, BCrypt.gensalt());
                PreparedStatement pst = con.prepareStatement("UPDATE user SET password = ? WHERE user_id = ?");
                pst.setString(1, hashed);
                pst.setInt(2, CONFIG.UserSession.getUserId());

                if (pst.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Password Updated Successfully!");
                    txtNewPass.setText("");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage());
            }
        });
    }

    private void updateImagePathInDb(String path) {
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
            PreparedStatement pst = con.prepareStatement("UPDATE user SET u_image = ? WHERE user_id = ?");
            pst.setString(1, path);
            pst.setInt(2, CONFIG.UserSession.getUserId());
            pst.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void displayImage() {
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:library_ba.db")) {
            PreparedStatement pst = con.prepareStatement("SELECT u_image FROM user WHERE user_id = ?");
            pst.setInt(1, CONFIG.UserSession.getUserId());
            ResultSet rs = pst.executeQuery();
            
            if (rs.next() && rs.getString("u_image") != null) {
                String path = rs.getString("u_image");
                ImageIcon icon = new ImageIcon(path);
                Image img = icon.getImage().getScaledInstance(120, 120, Image.SCALE_SMOOTH);
                avatar.setIcon(new ImageIcon(img));
                avatar.setText("");
            } else {
                avatar.setIcon(null);
                avatar.setText("👤");
                avatar.setFont(new Font("Segoe UI", Font.PLAIN, 80));
                avatar.setForeground(Color.WHITE);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void addInfoRow(JPanel p, GridBagConstraints gbc, int row, String label, String value) {
        gbc.gridy = row; gbc.gridx = 0;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        p.add(lbl, gbc);
        gbc.gridx = 1;
        p.add(new JLabel(value), gbc);
    }
}