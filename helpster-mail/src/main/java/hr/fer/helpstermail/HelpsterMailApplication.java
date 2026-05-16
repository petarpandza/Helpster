package hr.fer.helpstermail;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HelpsterMailApplication {

    public static void main(String[] args) {
        SpringApplication.run(HelpsterMailApplication.class, args);
    }

}
