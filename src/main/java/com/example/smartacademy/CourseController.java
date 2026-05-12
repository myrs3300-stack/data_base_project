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

public class CourseController {

    @FXML
    protected void goto_main(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(this.getClass().getResource("UserScreen.fxml"));
        Parent root = (Parent) loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }


    @FXML private TextField courseNameField;
    @FXML private TextArea descriptionArea;
    @FXML private TextField durationField;
    @FXML private TextField priceField;

    @FXML private ComboBox<InstructorItem> instructorComboBox;
    @FXML private ComboBox<ClassroomItem> classroomComboBox;

    @FXML private TextField searchField;

    @FXML private TableView<Course> coursesTable;
    @FXML private TableColumn<Course, Integer> courseIdColumn;
    @FXML private TableColumn<Course, String> courseNameColumn;
    @FXML private TableColumn<Course, String> descriptionColumn;
    @FXML private TableColumn<Course, Integer> durationColumn;
    @FXML private TableColumn<Course, Double> priceColumn;
    @FXML private TableColumn<Course, String> instructorColumn;
    @FXML private TableColumn<Course, String> classroomColumn;

    private final ObservableList<Course> coursesList = FXCollections.observableArrayList();
    private final ObservableList<InstructorItem> instructorsList = FXCollections.observableArrayList();
    private final ObservableList<ClassroomItem> classroomsList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        courseIdColumn.setCellValueFactory(new PropertyValueFactory<>("courseId"));
        courseNameColumn.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        durationColumn.setCellValueFactory(new PropertyValueFactory<>("duration"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        instructorColumn.setCellValueFactory(new PropertyValueFactory<>("instructorName"));
        classroomColumn.setCellValueFactory(new PropertyValueFactory<>("classroomName"));

        loadInstructors();
        loadClassrooms();
        loadCourses();

        coursesTable.setOnMouseClicked(event -> fillFieldsFromTable());
    }

    private void loadCourses() {
        coursesList.clear();

        String sql = """
                SELECT 
                    c.course_id,
                    c.course_name,
                    c.description,
                    c.duration,
                    c.price,
                    CONCAT(i.first_name, ' ', i.last_name) AS instructor_name,
                    cr.Room_Name AS classroom_name
                FROM Course c
                LEFT JOIN instructor i ON c.instructor_id = i.instructor_id
                LEFT JOIN Classroom cr ON c.Room_ID = cr.Room_ID
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                coursesList.add(new Course(
                        rs.getInt("course_id"),
                        rs.getString("course_name"),
                        rs.getString("description"),
                        rs.getInt("duration"),
                        rs.getDouble("price"),
                        rs.getString("instructor_name") == null ? "" : rs.getString("instructor_name"),
                        rs.getString("classroom_name") == null ? "" : rs.getString("classroom_name")
                ));
            }

            coursesTable.setItems(coursesList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load courses.");
            e.printStackTrace();
        }
    }

    private void loadInstructors() {
        instructorsList.clear();

        String sql = "SELECT instructor_id, first_name, last_name FROM instructor";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                instructorsList.add(new InstructorItem(
                        rs.getInt("instructor_id"),
                        rs.getString("first_name") + " " + rs.getString("last_name")
                ));
            }

            instructorComboBox.setItems(instructorsList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load instructors.");
            e.printStackTrace();
        }
    }

    private void loadClassrooms() {
        classroomsList.clear();

        String sql = "SELECT Room_ID, Room_Name FROM Classroom";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                classroomsList.add(new ClassroomItem(
                        rs.getInt("Room_ID"),
                        rs.getString("Room_Name")
                ));
            }

            classroomComboBox.setItems(classroomsList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load classrooms.");
            e.printStackTrace();
        }
    }

    @FXML
    private void addCourse() {
        if (!validateFields()) {
            return;
        }

        String sql = """
                INSERT INTO Course
                (course_name, description, duration, price, instructor_id, Room_ID)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, courseNameField.getText().trim());
            ps.setString(2, descriptionArea.getText().trim());
            ps.setInt(3, Integer.parseInt(durationField.getText().trim()));
            ps.setDouble(4, Double.parseDouble(priceField.getText().trim()));
            ps.setInt(5, instructorComboBox.getValue().getId());
            ps.setInt(6, classroomComboBox.getValue().getId());

            ps.executeUpdate();

            loadCourses();
            clearFields();

            showAlert("Success", "Course added successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to add course.");
            e.printStackTrace();
        }
    }

    @FXML
    private void updateCourse() {
        Course selected = coursesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a course from the table.");
            return;
        }

        if (!validateFields()) {
            return;
        }

        String sql = """
                UPDATE Course
                SET course_name = ?, description = ?, duration = ?, price = ?, instructor_id = ?, Room_ID = ?
                WHERE course_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, courseNameField.getText().trim());
            ps.setString(2, descriptionArea.getText().trim());
            ps.setInt(3, Integer.parseInt(durationField.getText().trim()));
            ps.setDouble(4, Double.parseDouble(priceField.getText().trim()));
            ps.setInt(5, instructorComboBox.getValue().getId());
            ps.setInt(6, classroomComboBox.getValue().getId());
            ps.setInt(7, selected.getCourseId());

            ps.executeUpdate();

            loadCourses();
            clearFields();

            showAlert("Success", "Course updated successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to update course.");
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteCourse() {
        Course selected = coursesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a course from the table.");
            return;
        }

        String sql = "DELETE FROM Course WHERE course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getCourseId());
            ps.executeUpdate();

            loadCourses();
            clearFields();

            showAlert("Success", "Course deleted successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to delete course.");
            e.printStackTrace();
        }
    }

    @FXML
    private void searchCourse() {
        coursesList.clear();

        String keyword = "%" + searchField.getText().trim() + "%";

        String sql = """
                SELECT 
                    c.course_id,
                    c.course_name,
                    c.description,
                    c.duration,
                    c.price,
                    CONCAT(i.first_name, ' ', i.last_name) AS instructor_name,
                    cr.Room_Name AS classroom_name
                FROM Course c
                LEFT JOIN instructor i ON c.instructor_id = i.instructor_id
                LEFT JOIN Classroom cr ON c.Room_ID = cr.Room_ID
                WHERE c.course_name LIKE ?
                   OR c.description LIKE ?
                   OR CONCAT(i.first_name, ' ', i.last_name) LIKE ?
                   OR cr.Room_Name LIKE ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, keyword);
            ps.setString(2, keyword);
            ps.setString(3, keyword);
            ps.setString(4, keyword);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                coursesList.add(new Course(
                        rs.getInt("course_id"),
                        rs.getString("course_name"),
                        rs.getString("description"),
                        rs.getInt("duration"),
                        rs.getDouble("price"),
                        rs.getString("instructor_name") == null ? "" : rs.getString("instructor_name"),
                        rs.getString("classroom_name") == null ? "" : rs.getString("classroom_name")
                ));
            }

            coursesTable.setItems(coursesList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to search courses.");
            e.printStackTrace();
        }
    }

    private void fillFieldsFromTable() {
        Course selected = coursesTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            courseNameField.setText(selected.getCourseName());
            descriptionArea.setText(selected.getDescription());
            durationField.setText(String.valueOf(selected.getDuration()));
            priceField.setText(String.valueOf(selected.getPrice()));

            selectInstructorByName(selected.getInstructorName());
            selectClassroomByName(selected.getClassroomName());
        }
    }

    private void selectInstructorByName(String name) {
        for (InstructorItem instructor : instructorsList) {
            if (instructor.getName().equals(name)) {
                instructorComboBox.setValue(instructor);
                return;
            }
        }
        instructorComboBox.setValue(null);
    }

    private void selectClassroomByName(String name) {
        for (ClassroomItem classroom : classroomsList) {
            if (classroom.getName().equals(name)) {
                classroomComboBox.setValue(classroom);
                return;
            }
        }
        classroomComboBox.setValue(null);
    }

    private boolean validateFields() {
        if (courseNameField.getText().trim().isEmpty()
                || durationField.getText().trim().isEmpty()
                || priceField.getText().trim().isEmpty()
                || instructorComboBox.getValue() == null
                || classroomComboBox.getValue() == null) {

            showAlert("Input Error", "Please fill all required fields.");
            return false;
        }

        try {
            Integer.parseInt(durationField.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Input Error", "Duration must be a number.");
            return false;
        }

        try {
            Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Input Error", "Price must be a number.");
            return false;
        }

        return true;
    }

    @FXML
    private void clearFields() {
        courseNameField.clear();
        descriptionArea.clear();
        durationField.clear();
        priceField.clear();
        searchField.clear();

        instructorComboBox.setValue(null);
        classroomComboBox.setValue(null);

        coursesTable.getSelectionModel().clearSelection();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static class InstructorItem {
        private final int id;
        private final String name;

        public InstructorItem(int id, String name) {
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

    public static class ClassroomItem {
        private final int id;
        private final String name;

        public ClassroomItem(int id, String name) {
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
