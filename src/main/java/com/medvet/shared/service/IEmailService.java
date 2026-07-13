package com.medvet.shared.service;

public interface IEmailService {
    void sendVerificationEmail(String toEmail, String token);
    void sendRecoveryEmail(String toEmail, String token);
    
}
