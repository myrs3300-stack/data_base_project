package com.example.smartacademy;

import java.time.LocalDate;

public class Student {

    private int studentId;
    private String firstName;
    private String lastName;
    private String email;
    private LocalDate dateOfBirth;

    public Student(int studentId, String firstName, String lastName, String email, LocalDate dateOfBirth) {
        this.studentId = studentId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.dateOfBirth = dateOfBirth;
    }

    public int getStudentId() {
        return studentId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }
}