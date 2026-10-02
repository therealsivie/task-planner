package it.sivieri.taskplanner.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * "Oggi" per tutta l'applicazione arriva da questo bean: i test lo sostituiscono con un orologio
 * fisso e simulano qualunque giorno, weekend compreso. Il fuso è quello di sistema (in Docker lo
 * fissa TZ nel compose.yaml).
 */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
