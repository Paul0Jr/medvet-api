package com.medvet.shared.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import static org.mockito.Mockito.*;

class EmailServiceTest {

    @InjectMocks
    private EmailService emailService;

    private RestClient restClientMock;
    private RestClient.RequestBodyUriSpec postMock;
    private RestClient.RequestBodySpec bodySpecMock;
    private RestClient.ResponseSpec responseSpecMock;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        restClientMock = mock(RestClient.class);
        postMock = mock(RestClient.RequestBodyUriSpec.class);
        bodySpecMock = mock(RestClient.RequestBodySpec.class);
        responseSpecMock = mock(RestClient.ResponseSpec.class);

        when(restClientMock.post()).thenReturn(postMock);
        when(postMock.uri(anyString())).thenReturn(bodySpecMock);
        when(bodySpecMock.header(anyString(), any())).thenReturn(bodySpecMock);
        when(bodySpecMock.contentType(any())).thenReturn(bodySpecMock);
        when(bodySpecMock.body(any(Object.class))).thenReturn(bodySpecMock);
        when(bodySpecMock.retrieve()).thenReturn(responseSpecMock);

        ReflectionTestUtils.setField(emailService, "restClient", restClientMock);
        ReflectionTestUtils.setField(emailService, "apiKey", "test-api-key");
        ReflectionTestUtils.setField(emailService, "fromEmail", "WebFAVET <onboarding@resend.dev>");
        ReflectionTestUtils.setField(emailService, "replyToEmail", "suporte@gmail.com");
    }

    @Test
    void sendVerificationEmail_ShouldCallResendApi_WhenApiKeyIsConfigured() {
        // Arrange
        String toEmail = "student@example.com";
        String code = "123456";

        // Act
        emailService.sendVerificationEmail(toEmail, code);

        // Assert
        verify(restClientMock, times(1)).post();
        verify(postMock, times(1)).uri("https://api.resend.com/emails");
        verify(bodySpecMock, times(1)).header("Authorization", "Bearer test-api-key");
    }

    @Test
    void sendVerificationEmail_ShouldNotCallResendApi_WhenApiKeyIsMissing() {
        // Arrange
        ReflectionTestUtils.setField(emailService, "apiKey", "");
        String toEmail = "student@example.com";
        String code = "123456";

        // Act
        emailService.sendVerificationEmail(toEmail, code);

        // Assert
        verify(restClientMock, never()).post();
    }

    @Test
    void sendRecoveryEmail_ShouldCallResendApi_WhenApiKeyIsConfigured() {
        // Arrange
        String toEmail = "student@example.com";
        String token = "recovery_token_123";

        // Act
        emailService.sendRecoveryEmail(toEmail, token);

        // Assert
        verify(restClientMock, times(1)).post();
        verify(postMock, times(1)).uri("https://api.resend.com/emails");
        verify(bodySpecMock, times(1)).header("Authorization", "Bearer test-api-key");
    }

    @Test
    void sendRecoveryEmail_ShouldNotCallResendApi_WhenApiKeyIsMissing() {
        // Arrange
        ReflectionTestUtils.setField(emailService, "apiKey", "");
        String toEmail = "student@example.com";
        String token = "recovery_token_123";

        // Act
        emailService.sendRecoveryEmail(toEmail, token);

        // Assert
        verify(restClientMock, never()).post();
    }
}
