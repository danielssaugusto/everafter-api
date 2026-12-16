package br.com.tacheon.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
@EnableAsync
@EnableScheduling
@EnableResilientMethods
public class ApplicationConfig {

    @Bean
    Clock clock(EverAfterProperties properties) {
        return Clock.system(properties.timeZone());
    }
}
