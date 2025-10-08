import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

public class PatientPanel extends JPanel {

    private JTable patientTable;
    private DefaultTableModel tableModel;
    private JTextField nameField, ageField, contactField;
    private JComboBox<String> genderComboBox;
    private JButton addButton, updateButton, deleteButton;

    public PatientPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setupTable();
        setupForm();
        loadPatients();
    }

    private void setupTable() {
        tableModel = new DefaultTableModel(new String[]{"ID", "Name", "Age", "Gender", "Contact"}, 0);
        patientTable = new JTable(tableModel);
        patientTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(patientTable), BorderLayout.CENTER);

        patientTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && patientTable.getSelectedRow() != -1) {
                int selectedRow = patientTable.getSelectedRow();
                nameField.setText(tableModel.getValueAt(selectedRow, 1).toString());
                ageField.setText(tableModel.getValueAt(selectedRow, 2).toString());
                genderComboBox.setSelectedItem(tableModel.getValueAt(selectedRow, 3).toString());
                contactField.setText(tableModel.getValueAt(selectedRow, 4).toString());
            }
        });
    }

    private void setupForm() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Manage Patients"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Form fields... (rest of the form setup is the same)
        gbc.gridx = 0; gbc.gridy = 0; formPanel.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1; nameField = new JTextField(20); formPanel.add(nameField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; formPanel.add(new JLabel("Age:"), gbc);
        gbc.gridx = 1; ageField = new JTextField(5); formPanel.add(ageField, gbc);
        gbc.gridx = 0; gbc.gridy = 2; formPanel.add(new JLabel("Gender:"), gbc);
        gbc.gridx = 1; genderComboBox = new JComboBox<>(new String[]{"Male", "Female", "Other"}); formPanel.add(genderComboBox, gbc);
        gbc.gridx = 0; gbc.gridy = 3; formPanel.add(new JLabel("Contact:"), gbc);
        gbc.gridx = 1; contactField = new JTextField(15); formPanel.add(contactField, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        addButton = new JButton("Add Patient");
        updateButton = new JButton("Update Patient");
        deleteButton = new JButton("Delete Patient");
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        formPanel.add(buttonPanel, gbc);
        add(formPanel, BorderLayout.SOUTH);

        addButton.addActionListener(e -> addPatient());
        updateButton.addActionListener(e -> updatePatient());
        deleteButton.addActionListener(e -> deletePatient());
    }

    private void loadPatients() {
        tableModel.setRowCount(0);
        String sql = "SELECT * FROM patients";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("id"));
                row.add(rs.getString("name"));
                row.add(rs.getInt("age"));
                row.add(rs.getString("gender"));
                row.add(rs.getString("contact"));
                tableModel.addRow(row);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading patients: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean validateInput() {
        if (nameField.getText().trim().isEmpty() || ageField.getText().trim().isEmpty() || contactField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields must be filled.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        try { Integer.parseInt(ageField.getText().trim()); } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Age must be a valid number.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private void addPatient() {
        if (!validateInput()) return;
        String name = nameField.getText().trim();
        int age = Integer.parseInt(ageField.getText().trim());
        String gender = (String) genderComboBox.getSelectedItem();
        String contact = contactField.getText().trim();
        String sql = "INSERT INTO patients (name, age, gender, contact) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setInt(2, age);
            pstmt.setString(3, gender);
            pstmt.setString(4, contact);
            if (pstmt.executeUpdate() > 0) {
                JOptionPane.showMessageDialog(this, "Patient added successfully!");
                loadPatients();
                clearForm();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error adding patient: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updatePatient() {
        int selectedRow = patientTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a patient to update.", "Selection Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!validateInput()) return;
        int id = (int) tableModel.getValueAt(selectedRow, 0);
        String name = nameField.getText().trim();
        int age = Integer.parseInt(ageField.getText().trim());
        String gender = (String) genderComboBox.getSelectedItem();
        String contact = contactField.getText().trim();
        String sql = "UPDATE patients SET name = ?, age = ?, gender = ?, contact = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setInt(2, age);
            pstmt.setString(3, gender);
            pstmt.setString(4, contact);
            pstmt.setInt(5, id);
            if (pstmt.executeUpdate() > 0) {
                JOptionPane.showMessageDialog(this, "Patient updated successfully!");
                loadPatients();
                clearForm();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error updating patient: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * NEW METHOD: Checks if a patient has any appointments.
     */
    private boolean hasAppointments(int patientId) {
        String sql = "SELECT COUNT(*) FROM appointments WHERE patient_id = ? AND status = 'Booked'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, patientId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            // Log the error, but for safety, assume there might be an appointment
            e.printStackTrace();
            return true;
        }
        return false;
    }

    /**
     * UPDATED METHOD: Now checks for appointments before deleting.
     */
    private void deletePatient() {
        int selectedRow = patientTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a patient to delete.", "Selection Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = (int) tableModel.getValueAt(selectedRow, 0);

        // --- NEW CHECK IS HERE ---
        if (hasAppointments(id)) {
            JOptionPane.showMessageDialog(this,
                    "This patient has existing appointments.\nPlease cancel or reschedule them before deleting the patient.",
                    "Deletion Prevented",
                    JOptionPane.WARNING_MESSAGE);
            return; // Stop the deletion process
        }

        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this patient?", "Confirm Deletion", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "DELETE FROM patients WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            if (pstmt.executeUpdate() > 0) {
                JOptionPane.showMessageDialog(this, "Patient deleted successfully!");
                loadPatients();
                clearForm();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error deleting patient: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        nameField.setText("");
        ageField.setText("");
        genderComboBox.setSelectedIndex(0);
        contactField.setText("");
        patientTable.clearSelection();
    }
}

