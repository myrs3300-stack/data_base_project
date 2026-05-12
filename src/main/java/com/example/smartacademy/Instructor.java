package com.example.smartacademy;


public class Instructor {

    private int instructorId;
    private String firstName;
    private String lastName;
    private String email;
    private String phones;
    private String specialties;

    public Instructor(int instructorId, String firstName, String lastName, String email, String phones, String specialties) {
        this.instructorId = instructorId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phones = phones;
        this.specialties = specialties;
    }

    public int getInstructorId() {
        return instructorId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getName() {
        return firstName + " " + lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhones() {
        return phones;
    }

    public String getSpecialties() {
        return specialties;
    }
}