package com.roommatefinder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RoommateFinderApplication {
    public static void main(String[] args) {
        SpringApplication.run(RoommateFinderApplication.class, args);
    }
}
