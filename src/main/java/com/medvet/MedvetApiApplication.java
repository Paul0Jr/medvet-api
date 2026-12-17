package com.medvet;

import java.nio.file.Files;
import java.nio.file.Path;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.cache.annotation.EnableCaching
@org.springframework.scheduling.annotation.EnableAsync
@SpringBootApplication
public class MedvetApiApplication {

	public static void main(String[] args) {
		Dotenv dotenv = null;
		if (Files.exists(Path.of(".env"))) {
			dotenv = Dotenv.configure().ignoreIfMissing().load();
		} else if (Files.exists(Path.of(".env.example"))) {
			dotenv = Dotenv.configure().filename(".env.example").ignoreIfMissing().load();
		}

		if (dotenv != null) {
			dotenv.entries().forEach(entry -> {
				String key = entry.getKey();
				String value = entry.getValue();
				if (value != null && !value.isBlank()
						&& System.getenv(key) == null
						&& System.getProperty(key) == null) {
					System.setProperty(key, value);
				}
			});
		}

		SpringApplication.run(MedvetApiApplication.class, args);
	}

}
