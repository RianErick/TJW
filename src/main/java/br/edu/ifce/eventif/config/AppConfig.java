package br.edu.ifce.eventif.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /** Relógio injetável: nos testes dá para fixar o "agora" (RN06). */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
