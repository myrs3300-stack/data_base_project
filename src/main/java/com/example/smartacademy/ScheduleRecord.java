package com.example.smartacademy;

import java.time.LocalDate;
import java.time.LocalTime;

public class ScheduleRecord {

    private int scheduleId;
    private LocalDate date;
    private LocalTime startTime;
    private int lessonDuration;
    private String courseName;
    private String attendanceStatus;

    public ScheduleRecord(int scheduleId, LocalDate date, LocalTime startTime,
                          int lessonDuration, String courseName, String attendanceStatus) {
        this.scheduleId = scheduleId;
        this.date = date;
        this.startTime = startTime;
        this.lessonDuration = lessonDuration;
        this.courseName = courseName;
        this.attendanceStatus = attendanceStatus;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public int getLessonDuration() {
        return lessonDuration;
    }

    public String getCourseName() {
        return courseName;
    }

    public String getAttendanceStatus() {
        return attendanceStatus;
    }
}