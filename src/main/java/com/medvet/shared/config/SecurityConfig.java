package com.medvet.shared.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${ADMIN_USERNAME}")
    private String adminUsername;

    @Value("${ADMIN_PASSWORD}")
    private String adminPassword;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> {})
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers(HttpMethod.GET, "/", "/matriz", "/docentes", "/grupos", "/links-uteis").permitAll()
                .requestMatchers("/css/**", "/images/**", "/js/**", "/login", "/cadastro", "/confirmacao", "/confirmacao/reenviar", "/recuperar-senha", "/redefinir-senha", "/webjars/**", "/error").permitAll()
                .requestMatchers("/api/students/me/subjects/**").hasRole("STUDENT")
                .requestMatchers("/perfil", "/perfil/**").hasRole("STUDENT")
                .requestMatchers("/simulador", "/simulador/**").hasRole("STUDENT")
                .requestMatchers(HttpMethod.POST, "/matriz/**", "/docentes/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/matriz/**", "/docentes/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/matriz/**", "/docentes/**").hasRole("ADMIN")
                .anyRequest().hasRole("ADMIN")
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .failureHandler((request, response, exception) -> {
                    String username = request.getParameter("username");
                    request.getSession().setAttribute("SPRING_SECURITY_LAST_USERNAME", username);
                    request.getSession().setAttribute("SPRING_SECURITY_LAST_EXCEPTION", exception);
                    response.sendRedirect("/login?error");
                })
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/")
                .permitAll()
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
