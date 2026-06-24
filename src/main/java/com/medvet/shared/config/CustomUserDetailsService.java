package com.medvet.shared.config;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final StudentRepository studentRepository;
    private final String adminUsername;
    private final String adminPassword;

    public CustomUserDetailsService(
            StudentRepository studentRepository,
            @Value("${ADMIN_USERNAME}") String adminUsername,
            @Value("${ADMIN_PASSWORD}") String adminPassword) {
        this.studentRepository = studentRepository;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (adminUsername.equals(username)) {
            return new CustomUserDetails(
                    adminUsername,
                    new BCryptPasswordEncoder().encode(adminPassword),
                    AuthorityUtils.createAuthorityList("ROLE_ADMIN"),
                    "Admin"
            );
        }

        Student student = studentRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado com o e-mail: " + username));

        // Extrai o primeiro e segundo nome do estudante
        String shortName = getFirstAndSecondName(student.getName());

        return new CustomUserDetails(
                student.getEmail(),
                student.getPassword(),
                student.isActive(), // enabled
                true,               // accountNonExpired
                true,               // credentialsNonExpired
                true,               // accountNonLocked
                AuthorityUtils.createAuthorityList("ROLE_STUDENT"),
                shortName
        );
    }

    private String getFirstAndSecondName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "Estudante";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0) {
            return "Estudante";
        }
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + parts[1];
    }
}
