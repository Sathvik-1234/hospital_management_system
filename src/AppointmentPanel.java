import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Vector;

public class AppointmentPanel extends JPanel {

    private JTable appointmentTable;
    private DefaultTableModel tableModel;
    private JComboBox<Patient> patientComboBox;
    private JComboBox<Doctor> doctorComboBox;
    private JTextField dateTimeField;
    private JButton bookButton, cancelButton, rescheduleButton;

    public AppointmentPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Table setup
        setupTable();

        // Form setup
        setupForm();

        // Load initial data
        loadAppointments();
        loadPatientsIntoComboBox();
        loadDoctorsIntoComboBox();
    }

    private void setupTable() {
        tableModel = new DefaultTableModel(new String[]{"ID", "Patient", "Doctor", "Time", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        appointmentTable = new JTable(tableModel);
        appointmentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(appointmentTable), BorderLayout.CENTER);

        appointmentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && appointmentTable.getSelectedRow() != -1) {
                int selectedRow = appointmentTable.getSelectedRow();
                // We can pre-fill form for rescheduling if needed, but it's complex.
                // For simplicity, we just enable cancel/reschedule buttons.
            }
        });
    }

    private void setupForm() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Manage Appointments"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Patient
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Patient:"), gbc);
        gbc.gridx = 1;
        patientComboBox = new JComboBox<>();
        formPanel.add(patientComboBox, gbc);

        // Doctor
        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(new JLabel("Doctor:"), gbc);
        gbc.gridx = 1;
        doctorComboBox = new JComboBox<>();
        formPanel.add(doctorComboBox, gbc);

        // Date and Time
        gbc.gridx = 0;
        gbc.gridy = 2;
        formPanel.add(new JLabel("Date & Time (yyyy-MM-dd HH:mm):"), gbc);
        gbc.gridx = 1;
        dateTimeField = new JTextField(20);
        formPanel.add(dateTimeField, gbc);

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        bookButton = new JButton("Book Appointment");
        cancelButton = new JButton("Cancel Appointment");
        rescheduleButton = new JButton("Reschedule");
        buttonPanel.add(bookButton);
        buttonPanel.add(cancelButton);
        buttonPanel.add(rescheduleButton);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        formPanel.add(buttonPanel, gbc);

        add(formPanel, BorderLayout.SOUTH);

        // Action Listeners
        bookButton.addActionListener(e -> bookAppointment());
        cancelButton.addActionListener(e -> cancelAppointment());
        rescheduleButton.addActionListener(e -> rescheduleAppointment());
    }

    private void loadAppointments() {
        tableModel.setRowCount(0);
        String sql = "SELECT a.id, p.name as patient_name, d.name as doctor_name, a.appointment_time, a.status " +
                "FROM appointments a " +
                "JOIN patients p ON a.patient_id = p.id " +
                "JOIN doctors d ON a.doctor_id = d.id " +
                "ORDER BY a.appointment_time DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("id"));
                row.add(rs.getString("patient_name"));
                row.add(rs.getString("doctor_name"));
                row.add(new SimpleDateFormat("yyyy-MM-dd HH:mm").format(rs.getTimestamp("appointment_time")));
                row.add(rs.getString("status"));
                tableModel.addRow(row);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading appointments: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadPatientsIntoComboBox() {
        patientComboBox.removeAllItems();
        String sql = "SELECT * FROM patients ORDER BY name";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                patientComboBox.addItem(new Patient(rs.getInt("id"), rs.getString("name"), rs.getInt("age"), rs.getString("gender"), rs.getString("contact")));
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading patients: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDoctorsIntoComboBox() {
        doctorComboBox.removeAllItems();
        String sql = "SELECT * FROM doctors ORDER BY name";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                doctorComboBox.addItem(new Doctor(rs.getInt("id"), rs.getString("name"), rs.getString("specialization")));
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading doctors: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean validateDateTime() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        format.setLenient(false);
        try {
            format.parse(dateTimeField.getText().trim());
            return true;
        } catch (ParseException e) {
            JOptionPane.showMessageDialog(this, "Invalid date/time format. Please use yyyy-MM-dd HH:mm.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return false;
        }
    }

    private boolean isConflict(int doctorId, Timestamp newTime) {
        // Check for appointments within a +/- 30 minute window for the same doctor
        String sql = "SELECT COUNT(*) FROM appointments WHERE doctor_id = ? AND status = 'Booked' AND appointment_time BETWEEN ? AND ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, doctorId);
            pstmt.setTimestamp(2, new Timestamp(newTime.getTime() - 30 * 60 * 1000));
            pstmt.setTimestamp(3, new Timestamp(newTime.getTime() + 30 * 60 * 1000));
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }


    private void bookAppointment() {
        if (patientComboBox.getSelectedIndex() == -1 || doctorComboBox.getSelectedIndex() == -1) {
            JOptionPane.showMessageDialog(this, "Please select a patient and a doctor.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!validateDateTime()) return;

        Patient patient = (Patient) patientComboBox.getSelectedItem();
        Doctor doctor = (Doctor) doctorComboBox.getSelectedItem();
        Timestamp appointmentTime = null;
        try {
            appointmentTime = new Timestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm").parse(dateTimeField.getText().trim()).getTime());
        } catch (ParseException e) {
            // This case should be handled by validateDateTime, but as a safeguard:
            JOptionPane.showMessageDialog(this, "Error parsing date/time.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (isConflict(doctor.getId(), appointmentTime)) {
            JOptionPane.showMessageDialog(this, "Scheduling conflict! The doctor already has an appointment around this time.", "Conflict Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String sql = "INSERT INTO appointments (patient_id, doctor_id, appointment_time, status) VALUES (?, ?, ?, 'Booked')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, patient.getId());
            pstmt.setInt(2, doctor.getId());
            pstmt.setTimestamp(3, appointmentTime);
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                JOptionPane.showMessageDialog(this, "Appointment booked successfully!");
                loadAppointments();
                clearForm();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error booking appointment: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cancelAppointment() {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an appointment to cancel.", "Selection Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int appointmentId = (int) tableModel.getValueAt(selectedRow, 0);
        String currentStatus = tableModel.getValueAt(selectedRow, 4).toString();

        if (!currentStatus.equals("Booked")) {
            JOptionPane.showMessageDialog(this, "Only 'Booked' appointments can be cancelled.", "Action Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to cancel this appointment?", "Confirm Cancellation", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "UPDATE appointments SET status = 'Cancelled' WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, appointmentId);
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                JOptionPane.showMessageDialog(this, "Appointment cancelled successfully!");
                loadAppointments();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error cancelling appointment: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void rescheduleAppointment() {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an appointment to reschedule.", "Selection Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String newDateTimeStr = JOptionPane.showInputDialog(this, "Enter new date and time (yyyy-MM-dd HH:mm):");
        if (newDateTimeStr == null || newDateTimeStr.trim().isEmpty()) {
            return; // User cancelled
        }

        Timestamp newTimestamp;
        try {
            newTimestamp = new Timestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm").parse(newDateTimeStr.trim()).getTime());
        } catch (ParseException e) {
            JOptionPane.showMessageDialog(this, "Invalid date/time format.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int appointmentId = (int) tableModel.getValueAt(selectedRow, 0);
        int doctorId = getDoctorIdForAppointment(appointmentId);

        if (isConflict(doctorId, newTimestamp)) {
            JOptionPane.showMessageDialog(this, "Scheduling conflict with the new time!", "Conflict Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String sql = "UPDATE appointments SET appointment_time = ?, status = 'Booked' WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setTimestamp(1, newTimestamp);
            pstmt.setInt(2, appointmentId);
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                JOptionPane.showMessageDialog(this, "Appointment rescheduled successfully!");
                loadAppointments();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error rescheduling appointment: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private int getDoctorIdForAppointment(int appointmentId) {
        String sql = "SELECT doctor_id FROM appointments WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, appointmentId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("doctor_id");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1; // Should not happen in a consistent DB
    }

    private void clearForm() {
        patientComboBox.setSelectedIndex(-1);
        doctorComboBox.setSelectedIndex(-1);
        dateTimeField.setText("");
        appointmentTable.clearSelection();
    }
}
