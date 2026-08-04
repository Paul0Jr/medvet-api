package com.medvet.shared.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class EmailService implements IEmailService {

    @Value("${resend.api-key:}")
    private String apiKey;

    @Value("${resend.from-email:cadastro@support.webfavet.tech}")
    private String fromEmail;

    @Value("${resend.reply-to-email:}")
    private String replyToEmail;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    private final RestClient restClient = RestClient.create();

    @Override
    @Async
    public void sendVerificationEmail(String toEmail, String token) {
        String link = getCleanBaseUrl() + "/confirmacao?token=" + token;
        System.out.println("=================================================");
        System.out.println("LINK DE VERIFICAÇÃO GERADO PARA: " + toEmail);
        System.out.println("LINK: " + link);
        System.out.println("=================================================");

        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.out.println("Aviso: RESEND_API_KEY não está configurada. O e-mail real não foi enviado.");
            return;
        }

        try {
            String htmlBody = "<div style=\"font-family: 'Inter', sans-serif; max-width: 600px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 16px; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05);\">"
                    + "  <div style=\"background: linear-gradient(135deg, #0f766e 0%, #14b8a6 100%); padding: 2.5rem 2rem; text-align: center;\">"
                    + "    <h1 style=\"color: #ffffff; margin: 0; font-size: 24px; font-weight: 800; letter-spacing: -0.025em;\">WebFAVET</h1>"
                    + "    <p style=\"color: #ccfbf1; margin: 4px 0 0 0; font-size: 14px;\">Confirmação de Conta Acadêmica</p>"
                    + "  </div>"
                    + "  <div style=\"padding: 2.5rem 2rem; background-color: #ffffff; color: #1e293b;\">"
                    + "    <h2 style=\"margin-top: 0; font-size: 20px; font-weight: 700; color: #0f766e;\">Olá!</h2>"
                    + "    <p style=\"font-size: 15px; line-height: 1.6; color: #475569;\">Ficamos muito felizes com o seu cadastro no WebFAVET. Para que você possa gerenciar seu histórico escolar e acessar a matriz curricular de medicina veterinária, confirme que este endereço de e-mail é seu.</p>"
                    + "    <div style=\"margin: 2rem 0; text-align: center;\">"
                    + "      <a href=\"" + link + "\" style=\"display: inline-block; padding: 12px 24px; background: linear-gradient(135deg, #0f766e 0%, #14b8a6 100%); color: #ffffff; text-decoration: none; font-weight: 700; border-radius: 8px; box-shadow: 0 4px 6px rgba(15,118,110,0.2);\">Confirmar Minha Conta</a>"
                    + "    </div>"
                    + "    <p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">Ou copie e cole o seguinte link no seu navegador:</p>"
                    + "    <p style=\"font-size: 12px; color: #0d9488; word-break: break-all;\">" + link + "</p>"
                    + "    <p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">O link é válido por 15 minutos.</p>"
                    + "    <hr style=\"border: 0; border-top: 1px solid #f1f5f9; margin: 2rem 0;\">"
                    + "    <p style=\"font-size: 12px; color: #94a3b8; margin: 0; text-align: center;\">Este é um e-mail automático. Por favor, não responda a esta mensagem.</p>"
                    + "  </div>"
                    + "</div>";

            String replyToValue = (replyToEmail != null && !replyToEmail.trim().isEmpty()) ? replyToEmail.trim() : null;

            ResendEmailRequest payload = new ResendEmailRequest(
                    fromEmail,
                    List.of(toEmail),
                    "Confirme seu cadastro no WebFAVET!",
                    htmlBody,
                    replyToValue
            );

            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            System.out.println("E-mail real enviado via Resend com sucesso para: " + toEmail);
        } catch (org.springframework.web.client.RestClientResponseException e) {
            System.err.println("Erro da API do Resend ao enviar para " + toEmail + " (Status " + e.getStatusCode() + "): " + e.getResponseBodyAsString());
        } catch (Exception e) {
            System.err.println("Erro inesperado ao enviar e-mail real via Resend para " + toEmail + ": " + e.getMessage());
        }
    }

    @Override
    @Async
    public void sendRecoveryEmail(String toEmail, String token) {
        String link = getCleanBaseUrl() + "/redefinir-senha?token=" + token;
        System.out.println("=================================================");
        System.out.println("LINK DE RECUPERAÇÃO DE SENHA GERADO PARA: " + toEmail);
        System.out.println("LINK: " + link);
        System.out.println("=================================================");

        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.out.println("Aviso: RESEND_API_KEY não está configurada. O e-mail real não foi enviado.");
            return;
        }

        try {
            String htmlBody = "<div style=\"font-family: 'Inter', sans-serif; max-width: 600px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 16px; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05);\">"
                    + "  <div style=\"background: linear-gradient(135deg, #0f766e 0%, #14b8a6 100%); padding: 2.5rem 2rem; text-align: center;\">"
                    + "    <h1 style=\"color: #ffffff; margin: 0; font-size: 24px; font-weight: 800; letter-spacing: -0.025em;\">WebFAVET</h1>"
                    + "    <p style=\"color: #ccfbf1; margin: 4px 0 0 0; font-size: 14px;\">Recuperação de Senha</p>"
                    + "  </div>"
                    + "  <div style=\"padding: 2.5rem 2rem; background-color: #ffffff; color: #1e293b;\">"
                    + "    <h2 style=\"margin-top: 0; font-size: 20px; font-weight: 700; color: #0f766e;\">Olá!</h2>"
                    + "    <p style=\"font-size: 15px; line-height: 1.6; color: #475569;\">Você solicitou a recuperação de senha para a sua conta acadêmica no WebFAVET. Clique no botão abaixo para escolher uma nova senha.</p>"
                    + "    <div style=\"margin: 2rem 0; text-align: center;\">"
                    + "      <a href=\"" + link + "\" style=\"display: inline-block; padding: 12px 24px; background: linear-gradient(135deg, #0f766e 0%, #14b8a6 100%); color: #ffffff; text-decoration: none; font-weight: 700; border-radius: 8px; box-shadow: 0 4px 6px rgba(15,118,110,0.2);\">Redefinir Minha Senha</a>"
                    + "    </div>"
                    + "    <p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">Ou copie e cole o seguinte link no seu navegador:</p>"
                    + "    <p style=\"font-size: 12px; color: #0d9488; word-break: break-all;\">" + link + "</p>"
                    + "    <p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">O link é válido por 10 minutos. Caso não tenha solicitado a redefinição de senha, desconsidere este e-mail.</p>"
                    + "    <hr style=\"border: 0; border-top: 1px solid #f1f5f9; margin: 2rem 0;\">"
                    + "    <p style=\"font-size: 12px; color: #94a3b8; margin: 0; text-align: center;\">Este é um e-mail automático. Por favor, não responda a esta mensagem.</p>"
                    + "  </div>"
                    + "</div>";

            String replyToValue = (replyToEmail != null && !replyToEmail.trim().isEmpty()) ? replyToEmail.trim() : null;

            ResendEmailRequest payload = new ResendEmailRequest(
                    fromEmail,
                    List.of(toEmail),
                    "Recupere sua senha no WebFAVET",
                    htmlBody,
                    replyToValue
            );

            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            System.out.println("E-mail real de recuperação enviado via Resend com sucesso para: " + toEmail);
        } catch (org.springframework.web.client.RestClientResponseException e) {
            System.err.println("Erro da API do Resend ao enviar e-mail de recuperação para " + toEmail + " (Status " + e.getStatusCode() + "): " + e.getResponseBodyAsString());
        } catch (Exception e) {
            System.err.println("Erro inesperado ao enviar e-mail real de recuperação para " + toEmail + ": " + e.getMessage());
        }
    }

    private String getCleanBaseUrl() {
        if (baseUrl == null) {
            return "";
        }
        String clean = baseUrl.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        return clean;
    }

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private record ResendEmailRequest(
            String from,
            List<String> to,
            String subject,
            String html,
            @com.fasterxml.jackson.annotation.JsonProperty("reply_to")
            String replyTo
    ) {}
}
