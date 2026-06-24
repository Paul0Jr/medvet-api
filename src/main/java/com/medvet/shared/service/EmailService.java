package com.medvet.shared.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Async
    public void sendVerificationEmail(String toEmail, String code) {
        // Fallback e log preventivo no console para facilitar testes
        System.out.println("=================================================");
        System.out.println("CÓDIGO DE VERIFICAÇÃO GERADO PARA: " + toEmail);
        System.out.println("CÓDIGO: " + code);
        System.out.println("=================================================");

        if (mailSender == null) {
            System.out.println("Aviso: JavaMailSender não está configurado. O e-mail real não foi enviado.");
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("Confirme seu cadastro no WebFAVET!");

            String htmlBody = "<div style=\"font-family: 'Inter', sans-serif; max-width: 600px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 16px; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05);\">"
                    + "  <div style=\"background: linear-gradient(135deg, #0f766e 0%, #14b8a6 100%); padding: 2.5rem 2rem; text-align: center;\">"
                    + "    <h1 style=\"color: #ffffff; margin: 0; font-size: 24px; font-weight: 800; letter-spacing: -0.025em;\">WebFAVET</h1>"
                    + "    <p style=\"color: #ccfbf1; margin: 4px 0 0 0; font-size: 14px;\">Confirmação de Conta Acadêmica</p>"
                    + "  </div>"
                    + "  <div style=\"padding: 2.5rem 2rem; background-color: #ffffff; color: #1e293b;\">"
                    + "    <h2 style=\"margin-top: 0; font-size: 20px; font-weight: 700; color: #0f766e;\">Olá!</h2>"
                    + "    <p style=\"font-size: 15px; line-height: 1.6; color: #475569;\">Ficamos muito felizes com o seu cadastro no WebFAVET. Para que você possa gerenciar seu histórico escolar e acessar a grade curricular de medicina veterinária, confirme que este endereço de e-mail é seu.</p>"
                    + "    <div style=\"margin: 2rem 0; padding: 1.5rem; background-color: #f0fdfa; border: 1px dashed #2dd4bf; border-radius: 12px; text-align: center;\">"
                    + "      <p style=\"margin: 0 0 8px 0; font-size: 12px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.05em; color: #0d9488;\">Seu Código de Verificação</p>"
                    + "      <span style=\"font-size: 32px; font-weight: 800; letter-spacing: 0.1em; color: #0f766e;\">" + code + "</span>"
                    + "    </div>"
                    + "    <p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">Insira este código na tela de confirmação do sistema para ativar sua conta. O código é válido por 15 minutos.</p>"
                    + "    <hr style=\"border: 0; border-top: 1px solid #f1f5f9; margin: 2rem 0;\">"
                    + "    <p style=\"font-size: 12px; color: #94a3b8; margin: 0; text-align: center;\">Se você não realizou esta solicitação, desconsidere este e-mail.</p>"
                    + "  </div>"
                    + "</div>";

            helper.setText(htmlBody, true);
            mailSender.send(message);
            System.out.println("E-mail real enviado com sucesso para: " + toEmail);
        } catch (Exception e) {
            System.err.println("Erro ao enviar e-mail real para " + toEmail + ": " + e.getMessage());
        }
    }
}
