package com.example.demo.todo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class TodoConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
