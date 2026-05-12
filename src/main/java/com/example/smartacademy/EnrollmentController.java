package com.example.smartacademy;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.*;
import java.time.LocalDate;

public class EnrollmentController {

    @FXML
    protected void goto_main(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(this.getClass().getResource("UserScreen.fxml"));
        Parent root = (Parent) loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }


    @FXML private ComboBox<StudentItem> studentComboBox;
    @FXML private ComboBox<CourseItem> courseComboBox;
    @FXML private DatePicker enrollmentDatePicker;
    @FXML private TextField searchField;

    @FXML private TableView<Enrollment> enrollmentTable;
    @FXML private TableColumn<Enrollment, Integer> enrollmentIdColumn;
    @FXML private TableColumn<Enrollment, String> studentColumn;
    @FXML private TableColumn<Enrollment, String> courseColumn;
    @FXML private TableColumn<Enrollment, LocalDate> dateColumn;

    private final ObservableList<Enrollment> enrollmentList = FXCollections.observableArrayList();
    private final ObservableList<StudentItem> studentsList = FXCollections.observableArrayList();
    private final ObservableList<CourseItem> coursesList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        enrollmentIdColumn.setCellValueFactory(new PropertyValueFactory<>("enrollmentId"));
        studentColumn.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        courseColumn.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("enrollmentDate"));

        loadStudents();
        loadCourses();
        loadEnrollments();

        enrollmentTable.setOnMouseClicked(event -> fillFieldsFromTable());
    }

    private void loadStudents() {
        studentsList.clear();

        String sql = "SELECT Student_ID, First_Name, Last_Name FROM Student";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                studentsList.add(new StudentItem(
                        rs.getInt("Student_ID"),
                        rs.getString("First_Name") + " " + rs.getString("Last_Name")
                ));
            }

            studentComboBox.setItems(studentsList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load students.");
            e.printStackTrace();
        }
    }

    private void loadCourses() {
        coursesList.clear();

        String sql = "SELECT course_id, course_name FROM Course";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                coursesList.add(new CourseItem(
                        rs.getInt("course_id"),
                        rs.getString("course_name")
                ));
            }

            courseComboBox.setItems(coursesList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load courses.");
            e.printStackTrace();
        }
    }

    private void loadEnrollments() {
        enrollmentList.clear();

        String sql = """
                SELECT 
                    e.Enrollment_ID,
                    e.Enrollment_Date,
                    CONCAT(s.First_Name, ' ', s.Last_Name) AS student_name,
                    c.course_name
                FROM Enrollment e
                JOIN Student s ON e.Student_ID = s.Student_ID
                JOIN Course c ON e.course_id = c.course_id
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Date dbDate = rs.getDate("Enrollment_Date");

                enrollmentList.add(new Enrollment(
                        rs.getInt("Enrollment_ID"),
                        rs.getString("student_name"),
                        rs.getString("course_name"),
                        dbDate == null ? null : dbDate.toLocalDate()
                ));
            }

            enrollmentTable.setItems(enrollmentList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load enrollments.");
            e.printStackTrace();
        }
    }

    @FXML
    private void addEnrollment() {
        if (!validateFields()) {
            return;
        }

        String sql = """
                INSERT INTO Enrollment (Enrollment_Date, course_id, Student_ID)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(enrollmentDatePicker.getValue()));
            ps.setInt(2, courseComboBox.getValue().getId());
            ps.setInt(3, studentComboBox.getValue().getId());

            ps.executeUpdate();

            loadEnrollments();
            clearFields();

            showAlert("Success", "Enrollment added successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to add enrollment.");
            e.printStackTrace();
        }
    }

    @FXML
    private void updateEnrollment() {
        Enrollment selected = enrollmentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select an enrollment.");
            return;
        }

        if (!validateFields()) {
            return;
        }

        String sql = """
                UPDATE Enrollment
                SET Enrollment_Date = ?, course_id = ?, Student_ID = ?
                WHERE Enrollment_ID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(enrollmentDatePicker.getValue()));
            ps.setInt(2, courseComboBox.getValue().getId());
            ps.setInt(3, studentComboBox.getValue().getId());
            ps.setInt(4, selected.getEnrollmentId());

            ps.executeUpdate();

            loadEnrollments();
            clearFields();

            showAlert("Success", "Enrollment updated successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to update enrollment.");
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteEnrollment() {
        Enrollment selected = enrollmentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select an enrollment.");
            return;
        }

        String sql = "DELETE FROM Enrollment WHERE Enrollment_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getEnrollmentId());
            ps.executeUpdate();

            loadEnrollments();
            clearFields();

            showAlert("Success", "Enrollment deleted successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to delete enrollment.");
            e.printStackTrace();
        }
    }

    @FXML
    private void searchEnrollment() {
        enrollmentList.clear();

        String keyword = "%" + searchField.getText().trim() + "%";

        String sql = """
                SELECT 
                    e.Enrollment_ID,
                    e.Enrollment_Date,
                    CONCAT(s.First_Name, ' ', s.Last_Name) AS student_name,
                    c.course_name
                FROM Enrollment e
                JOIN Student s ON e.Student_ID = s.Student_ID
                JOIN Course c ON e.course_id = c.course_id
                WHERE CONCAT(s.First_Name, ' ', s.Last_Name) LIKE ?
                   OR c.course_name LIKE ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, keyword);
            ps.setString(2, keyword);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Date dbDate = rs.getDate("Enrollment_Date");

                enrollmentList.add(new Enrollment(
                        rs.getInt("Enrollment_ID"),
                        rs.getString("student_name"),
                        rs.getString("course_name"),
                        dbDate == null ? null : dbDate.toLocalDate()
                ));
            }

            enrollmentTable.setItems(enrollmentList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to search enrollment.");
            e.printStackTrace();
        }
    }

    private void fillFieldsFromTable() {
        Enrollment selected = enrollmentTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            enrollmentDatePicker.setValue(selected.getEnrollmentDate());
            selectStudentByName(selected.getStudentName());
            selectCourseByName(selected.getCourseName());
        }
    }

    private void selectStudentByName(String name) {
        for (StudentItem student : studentsList) {
            if (student.getName().equals(name)) {
                studentComboBox.setValue(student);
                return;
            }
        }

        studentComboBox.setValue(null);
    }

    private void selectCourseByName(String name) {
        for (CourseItem course : coursesList) {
            if (course.getName().equals(name)) {
                courseComboBox.setValue(course);
                return;
            }
        }

        courseComboBox.setValue(null);
    }

    private boolean validateFields() {
        if (studentComboBox.getValue() == null
                || courseComboBox.getValue() == null
                || enrollmentDatePicker.getValue() == null) {

            showAlert("Input Error", "Please select student, course, and date.");
            return false;
        }

        return true;
    }

    @FXML
    private void clearFields() {
        studentComboBox.setValue(null);
        courseComboBox.setValue(null);
        enrollmentDatePicker.setValue(null);
        searchField.clear();
        enrollmentTable.getSelectionModel().clearSelection();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static class StudentItem {
        private final int id;
        private final String name;

        public StudentItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static class CourseItem {
        private final int id;
        private final String name;

        public CourseItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

}
