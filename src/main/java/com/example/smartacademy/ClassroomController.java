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

public class ClassroomController {


    @FXML
    protected void goto_main(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(this.getClass().getResource("UserScreen.fxml"));
        Parent root = (Parent) loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    @FXML private TextField roomNameField;
    @FXML private TextField capacityField;
    @FXML private TextField searchField;

    @FXML private TableView<Classroom> classroomTable;
    @FXML private TableColumn<Classroom, Integer> roomIdColumn;
    @FXML private TableColumn<Classroom, String> roomNameColumn;
    @FXML private TableColumn<Classroom, Integer> capacityColumn;

    private final ObservableList<Classroom> classroomList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        roomIdColumn.setCellValueFactory(new PropertyValueFactory<>("roomId"));
        roomNameColumn.setCellValueFactory(new PropertyValueFactory<>("roomName"));
        capacityColumn.setCellValueFactory(new PropertyValueFactory<>("capacity"));

        loadClassrooms();

        classroomTable.setOnMouseClicked(event -> fillFieldsFromTable());
    }

    private void loadClassrooms() {
        classroomList.clear();

        String sql = "SELECT * FROM Classroom";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                classroomList.add(new Classroom(
                        rs.getInt("Room_ID"),
                        rs.getString("Room_Name"),
                        rs.getInt("Capacity")
                ));
            }

            classroomTable.setItems(classroomList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to load classrooms.");
            e.printStackTrace();
        }
    }

    @FXML
    private void addClassroom() {
        if (!validateFields()) {
            return;
        }

        String sql = "INSERT INTO Classroom (Room_Name, Capacity) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, roomNameField.getText().trim());
            ps.setInt(2, Integer.parseInt(capacityField.getText().trim()));

            ps.executeUpdate();

            loadClassrooms();
            clearFields();

            showAlert("Success", "Classroom added successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to add classroom.");
            e.printStackTrace();
        }
    }

    @FXML
    private void updateClassroom() {
        Classroom selected = classroomTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a classroom.");
            return;
        }

        if (!validateFields()) {
            return;
        }

        String sql = "UPDATE Classroom SET Room_Name = ?, Capacity = ? WHERE Room_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, roomNameField.getText().trim());
            ps.setInt(2, Integer.parseInt(capacityField.getText().trim()));
            ps.setInt(3, selected.getRoomId());

            ps.executeUpdate();

            loadClassrooms();
            clearFields();

            showAlert("Success", "Classroom updated successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to update classroom.");
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteClassroom() {
        Classroom selected = classroomTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Selection Error", "Please select a classroom.");
            return;
        }

        String sql = "DELETE FROM Classroom WHERE Room_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getRoomId());
            ps.executeUpdate();

            loadClassrooms();
            clearFields();

            showAlert("Success", "Classroom deleted successfully.");

        } catch (Exception e) {
            showAlert("Database Error", "Failed to delete classroom.");
            e.printStackTrace();
        }
    }

    @FXML
    private void searchClassroom() {
        classroomList.clear();

        String keyword = "%" + searchField.getText().trim() + "%";

        String sql = """
                SELECT * FROM Classroom
                WHERE Room_Name LIKE ?
                OR Capacity LIKE ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, keyword);
            ps.setString(2, keyword);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                classroomList.add(new Classroom(
                        rs.getInt("Room_ID"),
                        rs.getString("Room_Name"),
                        rs.getInt("Capacity")
                ));
            }

            classroomTable.setItems(classroomList);

        } catch (Exception e) {
            showAlert("Database Error", "Failed to search classrooms.");
            e.printStackTrace();
        }
    }

    private void fillFieldsFromTable() {
        Classroom selected = classroomTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            roomNameField.setText(selected.getRoomName());
            capacityField.setText(String.valueOf(selected.getCapacity()));
        }
    }

    private boolean validateFields() {
        if (roomNameField.getText().trim().isEmpty()
                || capacityField.getText().trim().isEmpty()) {

            showAlert("Input Error", "Please fill all fields.");
            return false;
        }

        try {
            int capacity = Integer.parseInt(capacityField.getText().trim());

            if (capacity <= 0) {
                showAlert("Input Error", "Capacity must be greater than zero.");
                return false;
            }

        } catch (Exception e) {
            showAlert("Input Error", "Capacity must be a number.");
            return false;
        }

        return true;
    }

    @FXML
    private void clearFields() {
        roomNameField.clear();
        capacityField.clear();
        searchField.clear();
        classroomTable.getSelectionModel().clearSelection();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}