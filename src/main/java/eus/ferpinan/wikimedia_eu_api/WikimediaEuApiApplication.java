package eus.ferpinan.wikimedia_eu_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class WikimediaEuApiApplication {
	public static void main(String[] args) {
		SpringApplication.run(WikimediaEuApiApplication.class, args);
	}
}
