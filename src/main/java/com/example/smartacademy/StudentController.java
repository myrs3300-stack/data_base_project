package com.example.smartacademy;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;

public class StudentController {

    @FXML
    protected void go_to_main(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(this.getClass().getResource("UserScreen.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(root);

        stage.setScene(scene);
        stage.show();
    }

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField emailField;
    @FXML private DatePicker dateOfBirthPicker;
    @FXML private TextField searchField;

    @FXML private Button addButton;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private Button searchButton;

    @FXML private TableView<Student> studentsTable;
    @FXML private TableColumn<Student, Integer> studentIdColumn;
    @FXML private TableColumn<Student, String> firstNameColumn;
    @FXML private TableColumn<Student, String> lastNameColumn;
    @FXML private TableColumn<Student, String> emailColumn;
    @FXML private TableColumn<Student, LocalDate> dateOfBirthColumn;

    private final ObservableList<Student> studentsList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        studentIdColumn.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        dateOfBirthColumn.setCellValueFactory(new PropertyValueFactory<>("dateOfBirth"));

        loadStudents();

        studentsTable.setOnMouseClicked(event -> fillFieldsFromTable());
    }

    private void loadStudents() {
        studentsList.clear();

        String sql = "SELECT * FROM Student";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Date dbDate = rs.getDate("Date_Of_Birth");

                studentsList.add(new Student(
                        rs.getInt("Student_ID"),
                        rs.getString("First_Name"),
                        rs.getString("Last_Name"),
                        rs.getString("Email"),
                        dbDate == null ? null : dbDate.toLocalDate()
                ));
            }

            studentsTable.setItems(studentsList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load students.");
            e.printStackTrace();
        }
    }

    @FXML
    private void addStudent() {
        if (!validateFields()) {
            return;
        }

        String sql = """
                INSERT INTO Student 
                (First_Name, Last_Name, Email, Date_Of_Birth) 
                VALUES (?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, firstNameField.getText().trim());
            ps.setString(2, lastNameField.getText().trim());
            ps.setString(3, emailField.getText().trim());
            ps.setDate(4, Date.valueOf(dateOfBirthPicker.getValue()));

            ps.executeUpdate();

            loadStudents();
            clearFields();

            showAlert("Success", "Student added successfully.");

        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert("Email Error", "This email already exists.");
        } catch (Exception e) {
            showAlert("Database Error", "Failed to add student.");
            e.printStackTrace();
        }
    }

    @FXML
    private void updateStudent() {
        Student selected = studentsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a student from the table.");
            return;
        }

        if (!validateFields()) {
            return;
        }

        String sql = """
                UPDATE Student 
                SET First_Name = ?, Last_Name = ?, Email = ?, Date_Of_Birth = ? 
                WHERE Student_ID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, firstNameField.getText().trim());
            ps.setString(2, lastNameField.getText().trim());
            ps.setString(3, emailField.getText().trim());
            ps.setDate(4, Date.valueOf(dateOfBirthPicker.getValue()));
            ps.setInt(5, selected.getStudentId());

            ps.executeUpdate();

            loadStudents();
            clearFields();

            showAlert("Success", "Student updated successfully.");

        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert("Email Error", "This email already exists.");
        } catch (Exception e) {
            showAlert("Database Error", "Failed to update student.");
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteStudent() {
        Student selected = studentsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a student from the table.");
            return;
        }

        String sql = "DELETE FROM Student WHERE Student_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getStudentId());
            ps.executeUpdate();

            loadStudents();
            clearFields();

            showAlert("Success", "Student deleted successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to delete student.");
            e.printStackTrace();
        }
    }

    @FXML
    private void searchStudents() {
        studentsList.clear();

        String keyword = "%" + searchField.getText().trim() + "%";

        String sql = """
                SELECT * FROM Student
                WHERE First_Name LIKE ?
                OR Last_Name LIKE ?
                OR Email LIKE ?
                OR Date_Of_Birth LIKE ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, keyword);
            ps.setString(2, keyword);
            ps.setString(3, keyword);
            ps.setString(4, keyword);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Date dbDate = rs.getDate("Date_Of_Birth");

                studentsList.add(new Student(
                        rs.getInt("Student_ID"),
                        rs.getString("First_Name"),
                        rs.getString("Last_Name"),
                        rs.getString("Email"),
                        dbDate == null ? null : dbDate.toLocalDate()
                ));
            }

            studentsTable.setItems(studentsList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to search students.");
            e.printStackTrace();
        }
    }

    private void fillFieldsFromTable() {
        Student selected = studentsTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            firstNameField.setText(selected.getFirstName());
            lastNameField.setText(selected.getLastName());
            emailField.setText(selected.getEmail());
            dateOfBirthPicker.setValue(selected.getDateOfBirth());
        }
    }

    private boolean validateFields() {
        if (firstNameField.getText().trim().isEmpty()
                || lastNameField.getText().trim().isEmpty()
                || emailField.getText().trim().isEmpty()
                || dateOfBirthPicker.getValue() == null) {

            showAlert("Input Error", "Please fill First Name, Last Name, Email, and Date of Birth.");
            return false;
        }

        return true;
    }

    private void clearFields() {
        firstNameField.clear();
        lastNameField.clear();
        emailField.clear();
        dateOfBirthPicker.setValue(null);
        searchField.clear();
        studentsTable.getSelectionModel().clearSelection();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}