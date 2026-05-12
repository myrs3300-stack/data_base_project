package com.example.smartacademy;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

public class PaymentsCertificatesController {

    @FXML private ComboBox<StudentItem> studentComboBox;
    @FXML private TextField amountField;
    @FXML private DatePicker paymentDatePicker;
    @FXML private ComboBox<String> paymentMethodComboBox;

    @FXML private ComboBox<String> certificateTypeComboBox;
    @FXML private DatePicker issueDatePicker;
    @FXML private ComboBox<String> certificateStatusComboBox;

    @FXML private TextField searchField;
    @FXML private Label messageLabel;

    @FXML private TableView<PaymentCertificateRecord> paymentsCertificatesTable;

    @FXML private TableColumn<PaymentCertificateRecord, String> studentColumn;
    @FXML private TableColumn<PaymentCertificateRecord, Double> amountColumn;
    @FXML private TableColumn<PaymentCertificateRecord, LocalDate> paymentDateColumn;
    @FXML private TableColumn<PaymentCertificateRecord, String> methodColumn;
    @FXML private TableColumn<PaymentCertificateRecord, String> certificateTypeColumn;
    @FXML private TableColumn<PaymentCertificateRecord, LocalDate> issueDateColumn;
    @FXML private TableColumn<PaymentCertificateRecord, String> statusColumn;

    private final ObservableList<StudentItem> studentsList = FXCollections.observableArrayList();
    private final ObservableList<PaymentCertificateRecord> recordsList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupComboBoxes();
        setupTable();
        loadStudents();
        loadRecords();

        paymentsCertificatesTable.setOnMouseClicked(event -> {
            PaymentCertificateRecord selected = paymentsCertificatesTable.getSelectionModel().getSelectedItem();

            if (selected != null) {
                fillFields(selected);
            }
        });
    }

    private void setupComboBoxes() {
        paymentMethodComboBox.setItems(FXCollections.observableArrayList(
                "Cash",
                "Card",
                "Bank Transfer",
                "Jawwal Pay",
                "Other"
        ));

        certificateTypeComboBox.setItems(FXCollections.observableArrayList(
                "Completion Certificate",
                "Attendance Certificate",
                "Achievement Certificate",
                "Training Certificate"
        ));

        certificateStatusComboBox.setItems(FXCollections.observableArrayList(
                "Issued",
                "Pending",
                "Cancelled"
        ));
    }

    private void setupTable() {
        studentColumn.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        paymentDateColumn.setCellValueFactory(new PropertyValueFactory<>("paymentDate"));
        methodColumn.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
        certificateTypeColumn.setCellValueFactory(new PropertyValueFactory<>("certificateType"));
        issueDateColumn.setCellValueFactory(new PropertyValueFactory<>("issueDate"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));

        paymentsCertificatesTable.setItems(recordsList);
    }

    private void loadStudents() {
        studentsList.clear();

        String sql = """
                SELECT Student_ID, First_Name, Last_Name
                FROM Student
                ORDER BY First_Name, Last_Name
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int studentId = rs.getInt("Student_ID");
                String studentName = rs.getString("First_Name") + " " + rs.getString("Last_Name");

                studentsList.add(new StudentItem(studentId, studentName));
            }

            studentComboBox.setItems(studentsList);

        } catch (Exception e) {
            showMessage("Failed to load students");
            e.printStackTrace();
        }
    }

    private void loadRecords() {
        recordsList.clear();

        String sql = """
                SELECT
                    p.Payment_ID,
                    c.Certificate_ID,
                    s.Student_ID,
                    CONCAT(s.First_Name, ' ', s.Last_Name) AS Student_Name,
                    p.Amount,
                    p.Payment_Date,
                    p.Payment_Method,
                    c.Certificate_Type,
                    c.Issue_Date,
                    c.Status
                FROM Payment p
                JOIN Student s ON p.Student_ID = s.Student_ID
                LEFT JOIN Certificate c ON c.Student_ID = s.Student_ID
                ORDER BY p.Payment_ID DESC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int certificateId = rs.getInt("Certificate_ID");

                recordsList.add(new PaymentCertificateRecord(
                        rs.getInt("Payment_ID"),
                        certificateId,
                        rs.getInt("Student_ID"),
                        rs.getString("Student_Name"),
                        rs.getDouble("Amount"),
                        toLocalDate(rs.getDate("Payment_Date")),
                        rs.getString("Payment_Method"),
                        rs.getString("Certificate_Type"),
                        toLocalDate(rs.getDate("Issue_Date")),
                        rs.getString("Status")
                ));
            }

            paymentsCertificatesTable.refresh();

        } catch (Exception e) {
            showMessage("Failed to load records");
            e.printStackTrace();
        }
    }

    @FXML
    public void addRecord() {
        StudentItem selectedStudent = studentComboBox.getValue();
        String amountText = amountField.getText().trim();
        LocalDate paymentDate = paymentDatePicker.getValue();
        String paymentMethod = paymentMethodComboBox.getValue();

        String certificateType = certificateTypeComboBox.getValue();
        LocalDate issueDate = issueDatePicker.getValue();
        String certificateStatus = certificateStatusComboBox.getValue();

        if (selectedStudent == null ||
                amountText.isEmpty() ||
                paymentDate == null ||
                paymentMethod == null ||
                certificateType == null ||
                issueDate == null ||
                certificateStatus == null) {

            showMessage("Please fill all fields");
            return;
        }

        double amount;

        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            showMessage("Amount must be a number");
            return;
        }

        if (amount <= 0) {
            showMessage("Amount must be greater than zero");
            return;
        }

        String paymentSql = """
                INSERT INTO Payment (Amount, Payment_Date, Payment_Method, Student_ID)
                VALUES (?, ?, ?, ?)
                """;

        String certificateSql = """
                INSERT INTO Certificate (Certificate_Type, Issue_Date, Status, Student_ID, course_id)
                VALUES (?, ?, ?, ?, NULL)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement paymentPs = conn.prepareStatement(paymentSql);
                 PreparedStatement certificatePs = conn.prepareStatement(certificateSql)) {

                paymentPs.setDouble(1, amount);
                paymentPs.setDate(2, Date.valueOf(paymentDate));
                paymentPs.setString(3, paymentMethod);
                paymentPs.setInt(4, selectedStudent.getStudentId());
                paymentPs.executeUpdate();

                certificatePs.setString(1, certificateType);
                certificatePs.setDate(2, Date.valueOf(issueDate));
                certificatePs.setString(3, certificateStatus);
                certificatePs.setInt(4, selectedStudent.getStudentId());
                certificatePs.executeUpdate();

                conn.commit();

                showMessage("Record added successfully");
                clearFields();
                loadRecords();

            } catch (Exception e) {
                conn.rollback();
                showMessage("Failed to add record");
                e.printStackTrace();
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (Exception e) {
            showMessage("Database connection error");
            e.printStackTrace();
        }
    }

    @FXML
    public void updateRecord() {
        PaymentCertificateRecord selected = paymentsCertificatesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Select a record first");
            return;
        }

        StudentItem selectedStudent = studentComboBox.getValue();
        String amountText = amountField.getText().trim();
        LocalDate paymentDate = paymentDatePicker.getValue();
        String paymentMethod = paymentMethodComboBox.getValue();

        String certificateType = certificateTypeComboBox.getValue();
        LocalDate issueDate = issueDatePicker.getValue();
        String certificateStatus = certificateStatusComboBox.getValue();

        if (selectedStudent == null ||
                amountText.isEmpty() ||
                paymentDate == null ||
                paymentMethod == null ||
                certificateType == null ||
                issueDate == null ||
                certificateStatus == null) {

            showMessage("Please fill all fields");
            return;
        }

        double amount;

        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            showMessage("Amount must be a number");
            return;
        }

        if (amount <= 0) {
            showMessage("Amount must be greater than zero");
            return;
        }

        String updatePaymentSql = """
                UPDATE Payment
                SET Amount = ?, Payment_Date = ?, Payment_Method = ?, Student_ID = ?
                WHERE Payment_ID = ?
                """;

        String updateCertificateSql = """
                UPDATE Certificate
                SET Certificate_Type = ?, Issue_Date = ?, Status = ?, Student_ID = ?
                WHERE Certificate_ID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement paymentPs = conn.prepareStatement(updatePaymentSql);
                 PreparedStatement certificatePs = conn.prepareStatement(updateCertificateSql)) {

                paymentPs.setDouble(1, amount);
                paymentPs.setDate(2, Date.valueOf(paymentDate));
                paymentPs.setString(3, paymentMethod);
                paymentPs.setInt(4, selectedStudent.getStudentId());
                paymentPs.setInt(5, selected.getPaymentId());
                paymentPs.executeUpdate();

                if (selected.getCertificateId() > 0) {
                    certificatePs.setString(1, certificateType);
                    certificatePs.setDate(2, Date.valueOf(issueDate));
                    certificatePs.setString(3, certificateStatus);
                    certificatePs.setInt(4, selectedStudent.getStudentId());
                    certificatePs.setInt(5, selected.getCertificateId());
                    certificatePs.executeUpdate();
                } else {
                    insertCertificateForStudent(conn, selectedStudent.getStudentId(), certificateType, issueDate, certificateStatus);
                }

                conn.commit();

                showMessage("Record updated successfully");
                clearFields();
                loadRecords();

            } catch (Exception e) {
                conn.rollback();
                showMessage("Failed to update record");
                e.printStackTrace();
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (Exception e) {
            showMessage("Database connection error");
            e.printStackTrace();
        }
    }

    private void insertCertificateForStudent(Connection conn, int studentId, String certificateType, LocalDate issueDate, String status) throws Exception {
        String sql = """
                INSERT INTO Certificate (Certificate_Type, Issue_Date, Status, Student_ID, course_id)
                VALUES (?, ?, ?, ?, NULL)
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, certificateType);
            ps.setDate(2, Date.valueOf(issueDate));
            ps.setString(3, status);
            ps.setInt(4, studentId);
            ps.executeUpdate();
        }
    }

    @FXML
    public void deleteRecord() {
        PaymentCertificateRecord selected = paymentsCertificatesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Select a record first");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete selected record?");
        confirm.setContentText("This will delete the selected payment and certificate.");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                deleteSelectedRecord(selected);
            }
        });
    }

    private void deleteSelectedRecord(PaymentCertificateRecord selected) {
        String deletePaymentSql = "DELETE FROM Payment WHERE Payment_ID = ?";
        String deleteCertificateSql = "DELETE FROM Certificate WHERE Certificate_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement paymentPs = conn.prepareStatement(deletePaymentSql);
                 PreparedStatement certificatePs = conn.prepareStatement(deleteCertificateSql)) {

                paymentPs.setInt(1, selected.getPaymentId());
                paymentPs.executeUpdate();

                if (selected.getCertificateId() > 0) {
                    certificatePs.setInt(1, selected.getCertificateId());
                    certificatePs.executeUpdate();
                }

                conn.commit();

                showMessage("Record deleted successfully");
                clearFields();
                loadRecords();

            } catch (Exception e) {
                conn.rollback();
                showMessage("Failed to delete record");
                e.printStackTrace();
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (Exception e) {
            showMessage("Database connection error");
            e.printStackTrace();
        }
    }

    @FXML
    public void searchRecord() {
        String keyword = searchField.getText().trim();

        if (keyword.isEmpty()) {
            loadRecords();
            return;
        }

        recordsList.clear();

        String sql = """
                SELECT
                    p.Payment_ID,
                    c.Certificate_ID,
                    s.Student_ID,
                    CONCAT(s.First_Name, ' ', s.Last_Name) AS Student_Name,
                    p.Amount,
                    p.Payment_Date,
                    p.Payment_Method,
                    c.Certificate_Type,
                    c.Issue_Date,
                    c.Status
                FROM Payment p
                JOIN Student s ON p.Student_ID = s.Student_ID
                LEFT JOIN Certificate c ON c.Student_ID = s.Student_ID
                WHERE
                    CONCAT(s.First_Name, ' ', s.Last_Name) LIKE ?
                    OR p.Payment_Method LIKE ?
                    OR c.Certificate_Type LIKE ?
                    OR c.Status LIKE ?
                ORDER BY p.Payment_ID DESC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String value = "%" + keyword + "%";

            ps.setString(1, value);
            ps.setString(2, value);
            ps.setString(3, value);
            ps.setString(4, value);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                recordsList.add(new PaymentCertificateRecord(
                        rs.getInt("Payment_ID"),
                        rs.getInt("Certificate_ID"),
                        rs.getInt("Student_ID"),
                        rs.getString("Student_Name"),
                        rs.getDouble("Amount"),
                        toLocalDate(rs.getDate("Payment_Date")),
                        rs.getString("Payment_Method"),
                        rs.getString("Certificate_Type"),
                        toLocalDate(rs.getDate("Issue_Date")),
                        rs.getString("Status")
                ));
            }

            paymentsCertificatesTable.refresh();

        } catch (Exception e) {
            showMessage("Search failed");
            e.printStackTrace();
        }
    }

    @FXML
    public void refreshTable() {
        searchField.clear();
        loadRecords();
        showMessage("Table refreshed");
    }

    @FXML
    public void clearFields() {
        studentComboBox.getSelectionModel().clearSelection();
        amountField.clear();
        paymentDatePicker.setValue(null);
        paymentMethodComboBox.getSelectionModel().clearSelection();

        certificateTypeComboBox.getSelectionModel().clearSelection();
        issueDatePicker.setValue(null);
        certificateStatusComboBox.getSelectionModel().clearSelection();

        searchField.clear();
        paymentsCertificatesTable.getSelectionModel().clearSelection();

        showMessage("");
    }

    private void fillFields(PaymentCertificateRecord selected) {
        for (StudentItem student : studentsList) {
            if (student.getStudentId() == selected.getStudentId()) {
                studentComboBox.setValue(student);
                break;
            }
        }

        amountField.setText(String.valueOf(selected.getAmount()));
        paymentDatePicker.setValue(selected.getPaymentDate());
        paymentMethodComboBox.setValue(selected.getPaymentMethod());

        certificateTypeComboBox.setValue(selected.getCertificateType());
        issueDatePicker.setValue(selected.getIssueDate());
        certificateStatusComboBox.setValue(selected.getStatus());
    }

    @FXML
    public void goto_main() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("UserScreen.fxml"));

            Stage stage = (Stage) studentComboBox.getScene().getWindow();
            Scene scene = new Scene(root);

            stage.setScene(scene);
            stage.setTitle("Smart Academy Dashboard");
            stage.show();

        } catch (Exception e) {
            showMessage("Cannot open main screen");
            e.printStackTrace();
        }
    }

    private LocalDate toLocalDate(Date date) {
        if (date == null) {
            return null;
        }

        return date.toLocalDate();
    }

    private void showMessage(String message) {
        if (messageLabel != null) {
            messageLabel.setText(message);
        }
    }

    public static class StudentItem {
        private final int studentId;
        private final String studentName;

        public StudentItem(int studentId, String studentName) {
            this.studentId = studentId;
            this.studentName = studentName;
        }

        public int getStudentId() {
            return studentId;
        }

        public String getStudentName() {
            return studentName;
        }

        @Override
        public String toString() {
            return studentName;
        }
    }

    public static class PaymentCertificateRecord {
        private final int paymentId;
        private final int certificateId;
        private final int studentId;
        private final String studentName;
        private final double amount;
        private final LocalDate paymentDate;
        private final String paymentMethod;
        private final String certificateType;
        private final LocalDate issueDate;
        private final String status;

        public PaymentCertificateRecord(
                int paymentId,
                int certificateId,
                int studentId,
                String studentName,
                double amount,
                LocalDate paymentDate,
                String paymentMethod,
                String certificateType,
                LocalDate issueDate,
                String status
        ) {
            this.paymentId = paymentId;
            this.certificateId = certificateId;
            this.studentId = studentId;
            this.studentName = studentName;
            this.amount = amount;
            this.paymentDate = paymentDate;
            this.paymentMethod = paymentMethod;
            this.certificateType = certificateType;
            this.issueDate = issueDate;
            this.status = status;
        }

        public int getPaymentId() {
            return paymentId;
        }

        public int getCertificateId() {
            return certificateId;
        }

        public int getStudentId() {
            return studentId;
        }

        public String getStudentName() {
            return studentName;
        }

        public double getAmount() {
            return amount;
        }

        public LocalDate getPaymentDate() {
            return paymentDate;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public String getCertificateType() {
            return certificateType;
        }

        public LocalDate getIssueDate() {
            return issueDate;
        }

        public String getStatus() {
            return status;
        }
    }
}