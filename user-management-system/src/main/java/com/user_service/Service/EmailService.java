package com.user_service.Service;

public interface EmailService {
    void sendEmail(String to, String subject, String body);
}