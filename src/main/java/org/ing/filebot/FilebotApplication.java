package org.ing.filebot;

import org.ing.filebot.config.FilebotProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(FilebotProperties.class)
public class FilebotApplication {

    public static void main(String[] args) {
        SpringApplication.run(FilebotApplication.class, args);
    }
}
