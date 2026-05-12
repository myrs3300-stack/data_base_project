
    package com.example.smartacademy;

import java.time.LocalDate;

    public class PaymentCertificateRecord {

        private int paymentId;
        private int certificateId;
        private String studentName;
        private double amount;
        private LocalDate paymentDate;
        private String paymentMethod;
        private String certificateType;
        private LocalDate issueDate;
        private String status;
        private String courseName;

        public PaymentCertificateRecord(int paymentId, int certificateId, String studentName,
                                        double amount, LocalDate paymentDate, String paymentMethod,
                                        String certificateType, LocalDate issueDate,
                                        String status, String courseName) {
            this.paymentId = paymentId;
            this.certificateId = certificateId;
            this.studentName = studentName;
            this.amount = amount;
            this.paymentDate = paymentDate;
            this.paymentMethod = paymentMethod;
            this.certificateType = certificateType;
            this.issueDate = issueDate;
            this.status = status;
            this.courseName = courseName;
        }

        public int getPaymentId() {
            return paymentId;
        }

        public int getCertificateId() {
            return certificateId;
        }

        public String getStudentName() {
            return studentName;
        }

        public double getAmount() {
            return amount;
        }

        public LocalDate getPaymentDate() {
            return paymentDate;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public String getCertificateType() {
            return certificateType;
        }

        public LocalDate getIssueDate() {
            return issueDate;
        }

        public String getStatus() {
            return status;
        }

        public String getCourseName() {
            return courseName;
        }
    }

