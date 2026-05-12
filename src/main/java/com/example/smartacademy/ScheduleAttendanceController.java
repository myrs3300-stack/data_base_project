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
import java.time.LocalTime;

public class ScheduleAttendanceController {


    @FXML
    protected void goto_main(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(this.getClass().getResource("UserScreen.fxml"));
        Parent root = (Parent) loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    @FXML private DatePicker datePicker;
    @FXML private TextField timeField;
    @FXML private TextField durationField;
    @FXML private ComboBox<CourseItem> courseComboBox;

    @FXML private RadioButton presentRadio;
    @FXML private RadioButton absentRadio;

    @FXML private TextField searchField;

    @FXML private TableView<ScheduleRecord> attendanceTable;
    @FXML private TableColumn<ScheduleRecord, LocalDate> dateColumn;
    @FXML private TableColumn<ScheduleRecord, LocalTime> timeColumn;
    @FXML private TableColumn<ScheduleRecord, Integer> durationColumn;
    @FXML private TableColumn<ScheduleRecord, String> courseColumn;
    @FXML private TableColumn<ScheduleRecord, String> statusColumn;

    private final ObservableList<ScheduleRecord> scheduleList = FXCollections.observableArrayList();
    private final ObservableList<CourseItem> coursesList = FXCollections.observableArrayList();

    private ToggleGroup attendanceGroup;

    @FXML
    public void initialize() {
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        timeColumn.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        durationColumn.setCellValueFactory(new PropertyValueFactory<>("lessonDuration"));
        courseColumn.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("attendanceStatus"));

        attendanceGroup = new ToggleGroup();
        presentRadio.setToggleGroup(attendanceGroup);
        absentRadio.setToggleGroup(attendanceGroup);

        loadCourses();
        loadSchedules();

        attendanceTable.setOnMouseClicked(event -> fillFieldsFromTable());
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

    private void loadSchedules() {
        scheduleList.clear();

        String sql = """
                SELECT 
                    s.Schedule_ID,
                    s.Date,
                    s.Start_Time,
                    s.Lesson_Duration,
                    c.course_name,
                    a.Status
                FROM Schedule s
                JOIN Course c ON s.course_id = c.course_id
                LEFT JOIN Attendance a ON a.Date = s.Date
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Date dbDate = rs.getDate("Date");
                Time dbTime = rs.getTime("Start_Time");

                scheduleList.add(new ScheduleRecord(
                        rs.getInt("Schedule_ID"),
                        dbDate == null ? null : dbDate.toLocalDate(),
                        dbTime == null ? null : dbTime.toLocalTime(),
                        rs.getInt("Lesson_Duration"),
                        rs.getString("course_name"),
                        rs.getString("Status") == null ? "" : rs.getString("Status")
                ));
            }

            attendanceTable.setItems(scheduleList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load schedules.");
            e.printStackTrace();
        }
    }

    @FXML
    private void addSchedule() {
        if (!validateFields()) {
            return;
        }

        String insertScheduleSql = """
                INSERT INTO Schedule (Date, Start_Time, Lesson_Duration, course_id)
                VALUES (?, ?, ?, ?)
                """;

        String insertAttendanceSql = """
                INSERT INTO Attendance (Date, Status, Room_ID)
                SELECT ?, ?, Room_ID
                FROM Course
                WHERE course_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(insertScheduleSql)) {
                ps.setDate(1, Date.valueOf(datePicker.getValue()));
                ps.setTime(2, Time.valueOf(LocalTime.parse(timeField.getText().trim())));
                ps.setInt(3, Integer.parseInt(durationField.getText().trim()));
                ps.setInt(4, courseComboBox.getValue().getId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(insertAttendanceSql)) {
                ps.setDate(1, Date.valueOf(datePicker.getValue()));
                ps.setString(2, getSelectedStatus());
                ps.setInt(3, courseComboBox.getValue().getId());
                ps.executeUpdate();
            }

            conn.commit();

            loadSchedules();
            clearFields();
            showAlert("Success", "Schedule added successfully.");

        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert("Duplicate Error", "This course already has a schedule at this date and time.");
        } catch (Exception e) {
            showAlert("Database Error", "Failed to add schedule.");
            e.printStackTrace();
        }
    }

    @FXML
    private void updateSchedule() {
        ScheduleRecord selected = attendanceTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a schedule from the table.");
            return;
        }

        if (!validateFields()) {
            return;
        }

        String updateScheduleSql = """
                UPDATE Schedule
                SET Date = ?, Start_Time = ?, Lesson_Duration = ?, course_id = ?
                WHERE Schedule_ID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(updateScheduleSql)) {

            ps.setDate(1, Date.valueOf(datePicker.getValue()));
            ps.setTime(2, Time.valueOf(LocalTime.parse(timeField.getText().trim())));
            ps.setInt(3, Integer.parseInt(durationField.getText().trim()));
            ps.setInt(4, courseComboBox.getValue().getId());
            ps.setInt(5, selected.getScheduleId());

            ps.executeUpdate();

            loadSchedules();
            clearFields();
            showAlert("Success", "Schedule updated successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to update schedule.");
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteSchedule() {
        ScheduleRecord selected = attendanceTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a schedule from the table.");
            return;
        }

        String sql = "DELETE FROM Schedule WHERE Schedule_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getScheduleId());
            ps.executeUpdate();

            loadSchedules();
            clearFields();
            showAlert("Success", "Schedule deleted successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to delete schedule.");
            e.printStackTrace();
        }
    }

    @FXML
    private void searchSchedule() {
        scheduleList.clear();

        String keyword = "%" + searchField.getText().trim() + "%";

        String sql = """
                SELECT 
                    s.Schedule_ID,
                    s.Date,
                    s.Start_Time,
                    s.Lesson_Duration,
                    c.course_name,
                    a.Status
                FROM Schedule s
                JOIN Course c ON s.course_id = c.course_id
                LEFT JOIN Attendance a ON a.Date = s.Date
                WHERE c.course_name LIKE ?
                   OR a.Status LIKE ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, keyword);
            ps.setString(2, keyword);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Date dbDate = rs.getDate("Date");
                Time dbTime = rs.getTime("Start_Time");

                scheduleList.add(new ScheduleRecord(
                        rs.getInt("Schedule_ID"),
                        dbDate == null ? null : dbDate.toLocalDate(),
                        dbTime == null ? null : dbTime.toLocalTime(),
                        rs.getInt("Lesson_Duration"),
                        rs.getString("course_name"),
                        rs.getString("Status") == null ? "" : rs.getString("Status")
                ));
            }

            attendanceTable.setItems(scheduleList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to search schedule.");
            e.printStackTrace();
        }
    }

    private void fillFieldsFromTable() {
        ScheduleRecord selected = attendanceTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            datePicker.setValue(selected.getDate());
            timeField.setText(String.valueOf(selected.getStartTime()));
            durationField.setText(String.valueOf(selected.getLessonDuration()));
            selectCourseByName(selected.getCourseName());

            if ("Present".equalsIgnoreCase(selected.getAttendanceStatus())) {
                presentRadio.setSelected(true);
            } else if ("Absent".equalsIgnoreCase(selected.getAttendanceStatus())) {
                absentRadio.setSelected(true);
            } else {
                attendanceGroup.selectToggle(null);
            }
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

    private boolean validateFields() {
        if (datePicker.getValue() == null
                || timeField.getText().trim().isEmpty()
                || durationField.getText().trim().isEmpty()
                || courseComboBox.getValue() == null
                || attendanceGroup.getSelectedToggle() == null) {

            showAlert("Input Error", "Please fill all fields.");
            return false;
        }

        try {
            LocalTime.parse(timeField.getText().trim());
        } catch (Exception e) {
            showAlert("Input Error", "Time must be like 10:30 or 14:00.");
            return false;
        }

        try {
            Integer.parseInt(durationField.getText().trim());
        } catch (Exception e) {
            showAlert("Input Error", "Duration must be a number.");
            return false;
        }

        return true;
    }

    private String getSelectedStatus() {
        if (presentRadio.isSelected()) {
            return "Present";
        }

        if (absentRadio.isSelected()) {
            return "Absent";
        }

        return "";
    }

    @FXML
    private void clearFields() {
        datePicker.setValue(null);
        timeField.clear();
        durationField.clear();
        courseComboBox.setValue(null);
        searchField.clear();
        attendanceGroup.selectToggle(null);
        attendanceTable.getSelectionModel().clearSelection();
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
}
