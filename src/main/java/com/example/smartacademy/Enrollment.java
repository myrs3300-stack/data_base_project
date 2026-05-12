package com.example.smartacademy;

import java.time.LocalDate;

public class Enrollment {

    private int enrollmentId;
    private String studentName;
    private String courseName;
    private LocalDate enrollmentDate;

    public Enrollment(int enrollmentId, String studentName, String courseName, LocalDate enrollmentDate) {
        this.enrollmentId = enrollmentId;
        this.studentName = studentName;
        this.courseName = courseName;
        this.enrollmentDate = enrollmentDate;
    }

    public int getEnrollmentId() {
        return enrollmentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getCourseName() {
        return courseName;
    }

    public LocalDate getEnrollmentDate() {
        return enrollmentDate;
    }
}