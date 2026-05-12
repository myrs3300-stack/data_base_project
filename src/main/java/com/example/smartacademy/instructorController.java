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


public class instructorController {



    @FXML
    protected void go_to_main(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(this.getClass().getResource("UserScreen.fxml"));
        Parent root = (Parent) loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    @FXML private TextField nameField;
    @FXML private TextField emailField;

    @FXML private TextField phoneField;
    @FXML private ListView<String> phonesListView;

    @FXML private TextField specialtyField;
    @FXML private ListView<String> specialtiesListView;

    @FXML private TextField searchField;

    @FXML private TableView<Instructor> instructorsTable;
    @FXML private TableColumn<Instructor, Integer> instructorIdColumn;
    @FXML private TableColumn<Instructor, String> nameColumn;
    @FXML private TableColumn<Instructor, String> emailColumn;
    @FXML private TableColumn<Instructor, String> phonesColumn;
    @FXML private TableColumn<Instructor, String> specialtiesColumn;

    private final ObservableList<Instructor> instructorsList = FXCollections.observableArrayList();
    private final ObservableList<String> phonesList = FXCollections.observableArrayList();
    private final ObservableList<String> specialtiesList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        instructorIdColumn.setCellValueFactory(new PropertyValueFactory<>("instructorId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        phonesColumn.setCellValueFactory(new PropertyValueFactory<>("phones"));
        specialtiesColumn.setCellValueFactory(new PropertyValueFactory<>("specialties"));

        phonesListView.setItems(phonesList);
        specialtiesListView.setItems(specialtiesList);

        loadInstructors();

        instructorsTable.setOnMouseClicked(event -> fillFieldsFromTable());
    }

    private void loadInstructors() {
        instructorsList.clear();

        String sql = """
                SELECT 
                    i.instructor_id,
                    i.first_name,
                    i.last_name,
                    i.email,
                    GROUP_CONCAT(DISTINCT ip.phone SEPARATOR ', ') AS phones,
                    GROUP_CONCAT(DISTINCT isp.specialty SEPARATOR ', ') AS specialties
                FROM instructor i
                LEFT JOIN instructor_phone ip ON i.instructor_id = ip.instructor_id
                LEFT JOIN instructor_specialty isp ON i.instructor_id = isp.instructor_id
                GROUP BY i.instructor_id, i.first_name, i.last_name, i.email
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                instructorsList.add(new Instructor(
                        rs.getInt("instructor_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("phones") == null ? "" : rs.getString("phones"),
                        rs.getString("specialties") == null ? "" : rs.getString("specialties")
                ));
            }

            instructorsTable.setItems(instructorsList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load instructors.");
            e.printStackTrace();
        }
    }

    @FXML
    private void addPhone() {
        String phone = phoneField.getText().trim();

        if (phone.isEmpty()) {
            showAlert("Input Error", "Please enter a phone number.");
            return;
        }

        if (!phonesList.contains(phone)) {
            phonesList.add(phone);
            phoneField.clear();
        }
    }

    @FXML
    private void removePhone() {
        String selectedPhone = phonesListView.getSelectionModel().getSelectedItem();

        if (selectedPhone != null) {
            phonesList.remove(selectedPhone);
        }
    }

    @FXML
    private void addSpecialty() {
        String specialty = specialtyField.getText().trim();

        if (specialty.isEmpty()) {
            showAlert("Input Error", "Please enter a specialty.");
            return;
        }

        if (!specialtiesList.contains(specialty)) {
            specialtiesList.add(specialty);
            specialtyField.clear();
        }
    }

    @FXML
    private void removeSpecialty() {
        String selectedSpecialty = specialtiesListView.getSelectionModel().getSelectedItem();

        if (selectedSpecialty != null) {
            specialtiesList.remove(selectedSpecialty);
        }
    }

    @FXML
    private void addInstructor() {
        if (nameField.getText().trim().isEmpty() || emailField.getText().trim().isEmpty()) {
            showAlert("Input Error", "Please enter name and email.");
            return;
        }

        String[] nameParts = splitName(nameField.getText().trim());
        String firstName = nameParts[0];
        String lastName = nameParts[1];

        String insertInstructorSql = """
                INSERT INTO instructor (first_name, last_name, email)
                VALUES (?, ?, ?)
                """;

        String insertPhoneSql = """
                INSERT INTO instructor_phone (instructor_id, phone)
                VALUES (?, ?)
                """;

        String insertSpecialtySql = """
                INSERT INTO instructor_specialty (instructor_id, specialty)
                VALUES (?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(insertInstructorSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, firstName);
                ps.setString(2, lastName);
                ps.setString(3, emailField.getText().trim());
                ps.executeUpdate();

                ResultSet keys = ps.getGeneratedKeys();

                if (keys.next()) {
                    int instructorId = keys.getInt(1);

                    insertPhones(conn, insertPhoneSql, instructorId);
                    insertSpecialties(conn, insertSpecialtySql, instructorId);
                }
            }

            conn.commit();

            loadInstructors();
            clearFields();
            showAlert("Success", "Instructor added successfully.");

        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert("Email Error", "This email already exists.");
        } catch (Exception e) {
            showAlert("Database Error", "Failed to add instructor.");
            e.printStackTrace();
        }
    }

    @FXML
    private void updateInstructor() {
        Instructor selected = instructorsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select an instructor from the table.");
            return;
        }

        if (nameField.getText().trim().isEmpty() || emailField.getText().trim().isEmpty()) {
            showAlert("Input Error", "Please enter name and email.");
            return;
        }

        String[] nameParts = splitName(nameField.getText().trim());
        String firstName = nameParts[0];
        String lastName = nameParts[1];

        String updateInstructorSql = """
                UPDATE instructor
                SET first_name = ?, last_name = ?, email = ?
                WHERE instructor_id = ?
                """;

        String deletePhonesSql = "DELETE FROM instructor_phone WHERE instructor_id = ?";
        String deleteSpecialtiesSql = "DELETE FROM instructor_specialty WHERE instructor_id = ?";

        String insertPhoneSql = """
                INSERT INTO instructor_phone (instructor_id, phone)
                VALUES (?, ?)
                """;

        String insertSpecialtySql = """
                INSERT INTO instructor_specialty (instructor_id, specialty)
                VALUES (?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(updateInstructorSql)) {
                ps.setString(1, firstName);
                ps.setString(2, lastName);
                ps.setString(3, emailField.getText().trim());
                ps.setInt(4, selected.getInstructorId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(deletePhonesSql)) {
                ps.setInt(1, selected.getInstructorId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(deleteSpecialtiesSql)) {
                ps.setInt(1, selected.getInstructorId());
                ps.executeUpdate();
            }

            insertPhones(conn, insertPhoneSql, selected.getInstructorId());
            insertSpecialties(conn, insertSpecialtySql, selected.getInstructorId());

            conn.commit();

            loadInstructors();
            clearFields();
            showAlert("Success", "Instructor updated successfully.");

        } catch (SQLIntegrityConstraintViolationException e) {
            showAlert("Email Error", "This email already exists.");
        } catch (Exception e) {
            showAlert("Database Error", "Failed to update instructor.");
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteInstructor() {
        Instructor selected = instructorsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select an instructor from the table.");
            return;
        }

        String sql = "DELETE FROM instructor WHERE instructor_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getInstructorId());
            ps.executeUpdate();

            loadInstructors();
            clearFields();
            showAlert("Success", "Instructor deleted successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to delete instructor.");
            e.printStackTrace();
        }
    }

    @FXML
    private void searchInstructor() {
        instructorsList.clear();

        String keyword = "%" + searchField.getText().trim() + "%";

        String sql = """
                SELECT 
                    i.instructor_id,
                    i.first_name,
                    i.last_name,
                    i.email,
                    GROUP_CONCAT(DISTINCT ip.phone SEPARATOR ', ') AS phones,
                    GROUP_CONCAT(DISTINCT isp.specialty SEPARATOR ', ') AS specialties
                FROM instructor i
                LEFT JOIN instructor_phone ip ON i.instructor_id = ip.instructor_id
                LEFT JOIN instructor_specialty isp ON i.instructor_id = isp.instructor_id
                WHERE i.first_name LIKE ?
                   OR i.last_name LIKE ?
                   OR i.email LIKE ?
                   OR ip.phone LIKE ?
                   OR isp.specialty LIKE ?
                GROUP BY i.instructor_id, i.first_name, i.last_name, i.email
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, keyword);
            ps.setString(2, keyword);
            ps.setString(3, keyword);
            ps.setString(4, keyword);
            ps.setString(5, keyword);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                instructorsList.add(new Instructor(
                        rs.getInt("instructor_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("phones") == null ? "" : rs.getString("phones"),
                        rs.getString("specialties") == null ? "" : rs.getString("specialties")
                ));
            }

            instructorsTable.setItems(instructorsList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to search instructors.");
            e.printStackTrace();
        }
    }

    private void insertPhones(Connection conn, String sql, int instructorId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String phone : phonesList) {
                ps.setInt(1, instructorId);
                ps.setString(2, phone);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void insertSpecialties(Connection conn, String sql, int instructorId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String specialty : specialtiesList) {
                ps.setInt(1, instructorId);
                ps.setString(2, specialty);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void fillFieldsFromTable() {
        Instructor selected = instructorsTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            nameField.setText(selected.getName());
            emailField.setText(selected.getEmail());

            phonesList.clear();
            specialtiesList.clear();

            if (selected.getPhones() != null && !selected.getPhones().isEmpty()) {
                phonesList.addAll(selected.getPhones().split(", "));
            }

            if (selected.getSpecialties() != null && !selected.getSpecialties().isEmpty()) {
                specialtiesList.addAll(selected.getSpecialties().split(", "));
            }
        }
    }

    private String[] splitName(String fullName) {
        String[] parts = fullName.trim().split("\\s+", 2);

        String firstName = parts[0];
        String lastName = parts.length > 1 ? parts[1] : "";

        return new String[]{firstName, lastName};
    }

    private void clearFields() {
        nameField.clear();
        emailField.clear();
        phoneField.clear();
        specialtyField.clear();
        searchField.clear();

        phonesList.clear();
        specialtiesList.clear();

        instructorsTable.getSelectionModel().clearSelection();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

}
