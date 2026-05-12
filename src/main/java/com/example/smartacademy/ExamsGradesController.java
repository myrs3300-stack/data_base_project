package com.example.smartacademy;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.*;
import java.time.LocalDate;

import java.io.IOException;

public class ExamsGradesController {

    @FXML
    protected void goto_main(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(this.getClass().getResource("UserScreen.fxml"));
        Parent root = (Parent) loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    @FXML private TextField examNameField;
    @FXML private ComboBox<CourseItem> courseComboBox;
    @FXML private DatePicker examDatePicker;
    @FXML private TextField totalMarksField;

    @FXML private ComboBox<StudentItem> studentComboBox;
    @FXML private TextField gradeField;
    @FXML private TextField searchField;

    @FXML private TableView<GradeRecord> gradesTable;
    @FXML private TableColumn<GradeRecord, String> examNameColumn;
    @FXML private TableColumn<GradeRecord, String> courseColumn;
    @FXML private TableColumn<GradeRecord, LocalDate> examDateColumn;
    @FXML private TableColumn<GradeRecord, String> studentColumn;
    @FXML private TableColumn<GradeRecord, Double> gradeColumn;
    @FXML private TableColumn<GradeRecord, Double> totalMarksColumn;
    @FXML private TableColumn<GradeRecord, String> statusColumn;

    private final ObservableList<GradeRecord> gradesList = FXCollections.observableArrayList();
    private final ObservableList<CourseItem> coursesList = FXCollections.observableArrayList();
    private final ObservableList<StudentItem> studentsList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        examNameColumn.setCellValueFactory(new PropertyValueFactory<>("examName"));
        courseColumn.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        examDateColumn.setCellValueFactory(new PropertyValueFactory<>("examDate"));
        studentColumn.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        gradeColumn.setCellValueFactory(new PropertyValueFactory<>("grade"));
        totalMarksColumn.setCellValueFactory(new PropertyValueFactory<>("totalMarks"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));

        loadCourses();
        loadStudents();
        loadGrades();

        gradesTable.setOnMouseClicked(event -> fillFieldsFromTable());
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

    private void loadGrades() {
        gradesList.clear();

        String sql = """
                SELECT 
                    g.Grade_ID,
                    g.Mark,
                    e.Exam_ID,
                    e.Exam_Name,
                    e.Total_Marks,
                    e.Exam_Date,
                    c.course_name,
                    CONCAT(s.First_Name, ' ', s.Last_Name) AS student_name
                FROM Grade g
                JOIN Exam e ON g.Exam_ID = e.Exam_ID
                JOIN Course c ON e.course_id = c.course_id
                JOIN Student s ON g.Student_ID = s.Student_ID
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                double mark = rs.getDouble("Mark");
                double total = rs.getDouble("Total_Marks");

                gradesList.add(new GradeRecord(
                        rs.getInt("Grade_ID"),
                        rs.getInt("Exam_ID"),
                        rs.getString("Exam_Name"),
                        rs.getString("course_name"),
                        rs.getDate("Exam_Date").toLocalDate(),
                        rs.getString("student_name"),
                        mark,
                        total,
                        mark >= total * 0.5 ? "Passed" : "Failed"
                ));
            }

            gradesTable.setItems(gradesList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load grades.");
            e.printStackTrace();
        }
    }

    @FXML
    private void addGrade() {
        if (!validateFields()) {
            return;
        }

        String insertExamSql = """
                INSERT INTO Exam (Exam_Name, Total_Marks, Exam_Date, course_id)
                VALUES (?, ?, ?, ?)
                """;

        String insertGradeSql = """
                INSERT INTO Grade (Mark, Student_ID, Exam_ID)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            int examId;

            try (PreparedStatement ps = conn.prepareStatement(insertExamSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, examNameField.getText().trim());
                ps.setDouble(2, Double.parseDouble(totalMarksField.getText().trim()));
                ps.setDate(3, Date.valueOf(examDatePicker.getValue()));
                ps.setInt(4, courseComboBox.getValue().getId());

                ps.executeUpdate();

                ResultSet keys = ps.getGeneratedKeys();

                if (keys.next()) {
                    examId = keys.getInt(1);
                } else {
                    conn.rollback();
                    showAlert("Database Error", "Failed to create exam.");
                    return;
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertGradeSql)) {
                ps.setDouble(1, Double.parseDouble(gradeField.getText().trim()));
                ps.setInt(2, studentComboBox.getValue().getId());
                ps.setInt(3, examId);

                ps.executeUpdate();
            }

            conn.commit();

            loadGrades();
            clearFields();

            showAlert("Success", "Exam and grade added successfully.");

        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert("Duplicate Error", "This student already has a grade for this exam.");
        } catch (Exception e) {
            showAlert("Database Error", "Failed to add grade.");
            e.printStackTrace();
        }
    }

    @FXML
    private void updateGrade() {
        GradeRecord selected = gradesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a grade from the table.");
            return;
        }

        if (!validateFields()) {
            return;
        }

        String updateExamSql = """
                UPDATE Exam
                SET Exam_Name = ?, Total_Marks = ?, Exam_Date = ?, course_id = ?
                WHERE Exam_ID = ?
                """;

        String updateGradeSql = """
                UPDATE Grade
                SET Mark = ?, Student_ID = ?
                WHERE Grade_ID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(updateExamSql)) {
                ps.setString(1, examNameField.getText().trim());
                ps.setDouble(2, Double.parseDouble(totalMarksField.getText().trim()));
                ps.setDate(3, Date.valueOf(examDatePicker.getValue()));
                ps.setInt(4, courseComboBox.getValue().getId());
                ps.setInt(5, selected.getExamId());

                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(updateGradeSql)) {
                ps.setDouble(1, Double.parseDouble(gradeField.getText().trim()));
                ps.setInt(2, studentComboBox.getValue().getId());
                ps.setInt(3, selected.getGradeId());

                ps.executeUpdate();
            }

            conn.commit();

            loadGrades();
            clearFields();

            showAlert("Success", "Grade updated successfully.");

        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert("Duplicate Error", "This student already has a grade for this exam.");
        } catch (Exception e) {
            showAlert("Database Error", "Failed to update grade.");
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteGrade() {
        GradeRecord selected = gradesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a grade from the table.");
            return;
        }

        String sql = "DELETE FROM Grade WHERE Grade_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getGradeId());
            ps.executeUpdate();

            loadGrades();
            clearFields();

            showAlert("Success", "Grade deleted successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to delete grade.");
            e.printStackTrace();
        }
    }

    @FXML
    private void searchGrades() {
        gradesList.clear();

        String keyword = "%" + searchField.getText().trim() + "%";

        String sql = """
                SELECT 
                    g.Grade_ID,
                    g.Mark,
                    e.Exam_ID,
                    e.Exam_Name,
                    e.Total_Marks,
                    e.Exam_Date,
                    c.course_name,
                    CONCAT(s.First_Name, ' ', s.Last_Name) AS student_name
                FROM Grade g
                JOIN Exam e ON g.Exam_ID = e.Exam_ID
                JOIN Course c ON e.course_id = c.course_id
                JOIN Student s ON g.Student_ID = s.Student_ID
                WHERE e.Exam_Name LIKE ?
                   OR c.course_name LIKE ?
                   OR CONCAT(s.First_Name, ' ', s.Last_Name) LIKE ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, keyword);
            ps.setString(2, keyword);
            ps.setString(3, keyword);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                double mark = rs.getDouble("Mark");
                double total = rs.getDouble("Total_Marks");

                gradesList.add(new GradeRecord(
                        rs.getInt("Grade_ID"),
                        rs.getInt("Exam_ID"),
                        rs.getString("Exam_Name"),
                        rs.getString("course_name"),
                        rs.getDate("Exam_Date").toLocalDate(),
                        rs.getString("student_name"),
                        mark,
                        total,
                        mark >= total * 0.5 ? "Passed" : "Failed"
                ));
            }

            gradesTable.setItems(gradesList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to search grades.");
            e.printStackTrace();
        }
    }

    private void fillFieldsFromTable() {
        GradeRecord selected = gradesTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            examNameField.setText(selected.getExamName());
            examDatePicker.setValue(selected.getExamDate());
            totalMarksField.setText(String.valueOf(selected.getTotalMarks()));
            gradeField.setText(String.valueOf(selected.getGrade()));

            selectCourseByName(selected.getCourseName());
            selectStudentByName(selected.getStudentName());
        }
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

    private void selectStudentByName(String name) {
        for (StudentItem student : studentsList) {
            if (student.getName().equals(name)) {
                studentComboBox.setValue(student);
                return;
            }
        }

        studentComboBox.setValue(null);
    }

    private boolean validateFields() {
        if (examNameField.getText().trim().isEmpty()
                || courseComboBox.getValue() == null
                || studentComboBox.getValue() == null
                || examDatePicker.getValue() == null
                || totalMarksField.getText().trim().isEmpty()
                || gradeField.getText().trim().isEmpty()) {

            showAlert("Input Error", "Please fill all required fields.");
            return false;
        }

        double total;
        double grade;

        try {
            total = Double.parseDouble(totalMarksField.getText().trim());
        } catch (Exception e) {
            showAlert("Input Error", "Total marks must be a number.");
            return false;
        }

        try {
            grade = Double.parseDouble(gradeField.getText().trim());
        } catch (Exception e) {
            showAlert("Input Error", "Grade must be a number.");
            return false;
        }

        if (total <= 0) {
            showAlert("Input Error", "Total marks must be greater than zero.");
            return false;
        }

        if (grade < 0) {
            showAlert("Input Error", "Grade cannot be negative.");
            return false;
        }

        if (grade > total) {
            showAlert("Input Error", "Grade cannot be greater than total marks.");
            return false;
        }

        return true;
    }

    @FXML
    private void clearFields() {
        examNameField.clear();
        courseComboBox.setValue(null);
        examDatePicker.setValue(null);
        totalMarksField.clear();
        studentComboBox.setValue(null);
        gradeField.clear();
        searchField.clear();
        gradesTable.getSelectionModel().clearSelection();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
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
}
