package com.amine.taskflow.common.config;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class CoreConfig {

    /** Injected wherever "now" matters, so that expiry rules can be tested. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
