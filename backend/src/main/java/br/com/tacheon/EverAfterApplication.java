package br.com.tacheon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class EverAfterApplication {

    public static void main(String[] args) {
        SpringApplication.run(EverAfterApplication.class, args);
    }
}
