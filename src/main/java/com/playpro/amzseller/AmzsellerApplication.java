package com.playpro.amzseller;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan("com.playpro.amzseller.config")
public class AmzsellerApplication {

    public static void main(String[] args) {
        SpringApplication.run(AmzsellerApplication.class, args);
    }
}
