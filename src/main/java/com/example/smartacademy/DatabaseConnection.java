package com.example.smartacademy;
import java.sql.Connection;
import java.sql.DriverManager;

public class DatabaseConnection {

    public static Connection getConnection() {
        String dbName = "smart_academy_management_system";
        String dbUser = "12326371_project_db";
        String dbPassword = "25143114";

        String url = "jdbc:mysql://164.92.253.36:3306/" + dbName;

        try {
            return DriverManager.getConnection(url, dbUser, dbPassword);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}