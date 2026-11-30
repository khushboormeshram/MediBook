package com.medibook;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication @EnableScheduling
public class MediBookApplication {
    public static void main(String[] args) {
        // hibernate.jdbc.time_zone=UTC converts LocalTime columns using the JVM default zone.
        // Pin the JVM to UTC so doctor schedule times (TIME columns) are read back unshifted
        // on machines whose local zone is not UTC. Business logic uses the configured app zone.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(MediBookApplication.class, args);
    }
}
