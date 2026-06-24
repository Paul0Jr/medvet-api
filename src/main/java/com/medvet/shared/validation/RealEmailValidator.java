package com.medvet.shared.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.util.Hashtable;
import java.util.regex.Pattern;

public class RealEmailValidator implements ConstraintValidator<RealEmail, String> {

    // Regex de e-mail RFC 5322 robusta
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$"
    );

    @Override
    public boolean isValid(String email, ConstraintValidatorContext context) {
        if (email == null || email.trim().isEmpty()) {
            return true; // Deixa o @NotBlank lidar com valores nulos/vazios
        }

        // 1. Validação Sintática
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return false;
        }

        // 2. Validação de Domínio (Registros MX no DNS)
        String domain = email.substring(email.indexOf('@') + 1);
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            DirContext ictx = new InitialDirContext(env);
            Attributes attrs = ictx.getAttributes(domain, new String[]{"MX"});
            Attribute attr = attrs.get("MX");
            
            // Retorna true se houver pelo menos um registro MX configurado no domínio
            return attr != null && attr.size() > 0;
        } catch (Exception e) {
            // Em caso de falha de conexão DNS ou timeout (ex: ambiente offline de desenvolvimento ou CI),
            // fazemos fallback para true se o formato estiver sintaticamente correto.
            return true;
        }
    }
}
