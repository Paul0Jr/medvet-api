package com.medvet;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MedvetApiApplication {

	public static void main(String[] args) {
		// Carrega o arquivo .env para o sistema
		Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();

		// Define as propriedades para o Spring Boot usar
		dotenv.entries().forEach(entry -> {
			System.setProperty(entry.getKey(), entry.getValue());
		});

		SpringApplication.run(MedvetApiApplication.class, args);
	}

}
