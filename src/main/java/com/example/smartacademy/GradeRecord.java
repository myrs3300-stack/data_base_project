package com.example.smartacademy;

import java.time.LocalDate;

public class GradeRecord {

    private int gradeId;
    private int examId;
    private String examName;
    private String courseName;
    private LocalDate examDate;
    private String studentName;
    private double grade;
    private double totalMarks;
    private String status;

    public GradeRecord(int gradeId, int examId, String examName, String courseName,
                       LocalDate examDate, String studentName,
                       double grade, double totalMarks, String status) {
        this.gradeId = gradeId;
        this.examId = examId;
        this.examName = examName;
        this.courseName = courseName;
        this.examDate = examDate;
        this.studentName = studentName;
        this.grade = grade;
        this.totalMarks = totalMarks;
        this.status = status;
    }

    public int getGradeId() {
        return gradeId;
    }

    public int getExamId() {
        return examId;
    }

    public String getExamName() {
        return examName;
    }

    public String getCourseName() {
        return courseName;
    }

    public LocalDate getExamDate() {
        return examDate;
    }

    public String getStudentName() {
        return studentName;
    }

    public double getGrade() {
        return grade;
    }

    public double getTotalMarks() {
        return totalMarks;
    }

    public String getStatus() {
        return status;
    }
}