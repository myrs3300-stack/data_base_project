package com.example.smartacademy;

import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Properties;
import java.util.Random;

public class loginController {

    @FXML private TextField user;
    @FXML private PasswordField password;
    @FXML private Label WrongLogin;

    private String generatedCode;
    private String resetUsername;

    private String addUserGeneratedCode;
    private long addUserCodeTime;

    private static final String SENDER_EMAIL = "myrs3300@gmail.com";

    private static final String SENDER_PASSWORD = "abnb bpnt bsxc vqry";

    private static final String ADMIN_EMAIL = "s12326371@stu.najah.edu";

    @FXML
    private void loginClick() {
        String username = user.getText().trim();
        String pass = password.getText().trim();

        if (username.isEmpty() || pass.isEmpty()) {
            WrongLogin.setText("Enter username and password");
            return;
        }

        String sql = "SELECT * FROM Users WHERE username = ? AND password = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, pass);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                WrongLogin.setText("");
                openDashboard();
            } else {
                WrongLogin.setText("Wrong username or password");
            }

        } catch (Exception e) {
            WrongLogin.setText("Database error");
            e.printStackTrace();
        }
    }

    @FXML
    private void AddUser() {
        String username = user.getText().trim();
        String pass = password.getText().trim();

        if (username.isEmpty() || pass.isEmpty()) {
            WrongLogin.setText("Enter username and password");
            return;
        }

        // أول شيء نفحص هل اليوزر موجود أصلا
        if (usernameAlreadyExists(username)) {
            WrongLogin.setText("Username already exists");
            return;
        }

        // توليد كود وإرساله لإيميل الأدمن
        addUserGeneratedCode = generateCode();
        addUserCodeTime = System.currentTimeMillis();

        boolean sent = sendEmail(
                ADMIN_EMAIL,
                "Smart Academy Add Admin Code",
                "Your code to add a new admin is: " + addUserGeneratedCode
        );

        if (!sent) {
            WrongLogin.setText("Failed to send admin code");
            return;
        }

        WrongLogin.setText("Code sent to admin email");

        // بعد الإرسال نفتح Dialog عشان المستخدم يدخل الكود
        showAddUserCodeDialog(username, pass);
    }

    private void showAddUserCodeDialog(String username, String pass) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Admin Verification");
        dialog.setHeaderText("Enter the code sent to admin email");

        TextField codeField = new TextField();
        codeField.setPromptText("Verification Code");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.add(new Label("Code:"), 0, 0);
        grid.add(codeField, 1, 0);

        dialog.getDialogPane().setContent(grid);

        ButtonType verifyButton = new ButtonType("Verify", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(verifyButton, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(response -> {
            if (response == verifyButton) {
                String enteredCode = codeField.getText().trim();

                verifyCodeAndInsertUser(username, pass, enteredCode);
            }
        });
    }

    private void verifyCodeAndInsertUser(String username, String pass, String enteredCode) {
        if (enteredCode.isEmpty()) {
            WrongLogin.setText("Enter verification code");
            return;
        }

        if (addUserGeneratedCode == null) {
            WrongLogin.setText("Send code first");
            return;
        }

        long now = System.currentTimeMillis();

        // الكود صالح لمدة 5 دقائق
        if (now - addUserCodeTime > 5 * 60 * 1000) {
            WrongLogin.setText("Code expired, try again");
            addUserGeneratedCode = null;
            return;
        }

        if (!enteredCode.equals(addUserGeneratedCode)) {
            WrongLogin.setText("Wrong verification code");
            return;
        }

        insertAdminUser(username, pass);
    }

    private void insertAdminUser(String username, String pass) {
        String sql = "INSERT INTO Users (username, password, role) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, pass);
            ps.setString(3, "admin");

            ps.executeUpdate();

            WrongLogin.setText("User added successfully");

            user.clear();
            password.clear();

            addUserGeneratedCode = null;

        } catch (SQLIntegrityConstraintViolationException e) {
            WrongLogin.setText("Username already exists");
        } catch (Exception e) {
            WrongLogin.setText("Failed to add user");
            e.printStackTrace();
        }
    }

    private boolean usernameAlreadyExists(String username) {
        String sql = "SELECT username FROM Users WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            ResultSet rs = ps.executeQuery();

            return rs.next();

        } catch (Exception e) {
            WrongLogin.setText("Database error");
            e.printStackTrace();
            return true;
        }
    }

    @FXML
    private void forgotPassword() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Forgot Password");
        dialog.setHeaderText("Enter username and email");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");

        TextField emailField = new TextField();
        emailField.setPromptText("Email");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameField, 1, 0);

        grid.add(new Label("Email:"), 0, 1);
        grid.add(emailField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        ButtonType sendButton = new ButtonType("Send Code", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(sendButton, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(response -> {
            if (response == sendButton) {
                String username = usernameField.getText().trim();
                String email = emailField.getText().trim();

                if (username.isEmpty() || email.isEmpty()) {
                    WrongLogin.setText("Enter username and email");
                    return;
                }

                if (!userExists(username)) {
                    WrongLogin.setText("Username not found");
                    return;
                }

                generatedCode = generateCode();
                resetUsername = username;

                boolean sent = sendEmail(
                        email,
                        "Smart Academy Password Reset Code",
                        "Your password reset code is: " + generatedCode
                );

                if (sent) {
                    WrongLogin.setText("Code sent to email");
                    showResetPasswordDialog();
                } else {
                    WrongLogin.setText("Failed to send email");
                }
            }
        });
    }

    private boolean userExists(String username) {
        String sql = "SELECT * FROM Users WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();

            return rs.next();

        } catch (Exception e) {
            WrongLogin.setText("Database error");
            e.printStackTrace();
            return false;
        }
    }

    private String generateCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }

    private boolean sendEmail(String recipientEmail, String subject, String body) {
        try {
            Properties props = new Properties();

            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.port", "587");

            Session session = Session.getInstance(props, new jakarta.mail.Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD);
                }
            });

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(SENDER_EMAIL));
            message.setRecipients(
                    Message.RecipientType.TO,
                    InternetAddress.parse(recipientEmail)
            );

            message.setSubject(subject);
            message.setText(body);

            Transport.send(message);

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private void showResetPasswordDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reset Password");
        dialog.setHeaderText("Enter the code sent to your email");

        TextField codeField = new TextField();
        codeField.setPromptText("Reset Code");

        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("New Password");

        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm Password");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.add(new Label("Code:"), 0, 0);
        grid.add(codeField, 1, 0);

        grid.add(new Label("New Password:"), 0, 1);
        grid.add(newPasswordField, 1, 1);

        grid.add(new Label("Confirm Password:"), 0, 2);
        grid.add(confirmPasswordField, 1, 2);

        dialog.getDialogPane().setContent(grid);

        ButtonType resetButton = new ButtonType("Reset", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetButton, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(response -> {
            if (response == resetButton) {
                String code = codeField.getText().trim();
                String newPass = newPasswordField.getText().trim();
                String confirmPass = confirmPasswordField.getText().trim();

                resetPassword(code, newPass, confirmPass);
            }
        });
    }

    private void resetPassword(String code, String newPass, String confirmPass) {
        if (code.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            WrongLogin.setText("Fill all reset fields");
            return;
        }

        if (!code.equals(generatedCode)) {
            WrongLogin.setText("Wrong reset code");
            return;
        }

        if (!newPass.equals(confirmPass)) {
            WrongLogin.setText("Passwords do not match");
            return;
        }

        String sql = "UPDATE Users SET password = ? WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newPass);
            ps.setString(2, resetUsername);

            ps.executeUpdate();

            WrongLogin.setText("Password reset successfully");

            user.clear();
            password.clear();

            generatedCode = null;
            resetUsername = null;

        } catch (Exception e) {
            WrongLogin.setText("Failed to reset password");
            e.printStackTrace();
        }
    }

    private void openDashboard() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("UserScreen.fxml"));

            Stage stage = (Stage) user.getScene().getWindow();
            Scene scene = new Scene(root);

            stage.setScene(scene);
            stage.setTitle("Smart Academy Dashboard");
            stage.show();

        } catch (Exception e) {
            WrongLogin.setText("Cannot open dashboard");
            e.printStackTrace();
        }
    }
}