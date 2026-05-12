package com.example.smartacademy;

public class Course {

    private int courseId;
    private String courseName;
    private String description;
    private int duration;
    private double price;
    private String instructorName;
    private String classroomName;

    public Course(int courseId, String courseName, String description, int duration,
                  double price, String instructorName, String classroomName) {
        this.courseId = courseId;
        this.courseName = courseName;
        this.description = description;
        this.duration = duration;
        this.price = price;
        this.instructorName = instructorName;
        this.classroomName = classroomName;
    }

    public int getCourseId() {
        return courseId;
    }

    public String getCourseName() {
        return courseName;
    }

    public String getDescription() {
        return description;
    }

    public int getDuration() {
        return duration;
    }

    public double getPrice() {
        return price;
    }

    public String getInstructorName() {
        return instructorName;
    }

    public String getClassroomName() {
        return classroomName;
    }

    @Override
    public String toString() {
        return courseName;
    }
}