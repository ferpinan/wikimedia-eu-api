package eus.ferpinan.wikimedia_eu_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Wikimedia EU statistics API application.
 */
@SpringBootApplication
@EnableScheduling
public class WikimediaEuApiApplication {

	/**
	 * Starts the Spring Boot application.
	 *
	 * @param args command-line arguments passed to the application
	 */
	public static void main(String[] args) {
		SpringApplication.run(WikimediaEuApiApplication.class, args);
	}
}
