module com.example.smartacademy {

    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires javafx.base;
    requires javafx.graphics;
    requires jakarta.mail;
    opens com.example.smartacademy to javafx.fxml;

    exports com.example.smartacademy;
}