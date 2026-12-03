package com.ehealthcare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// We do our own login with JWT, so Spring's default "generated password" user is switched off.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class EHealthcareApplication {

    public static void main(String[] args) {
        SpringApplication.run(EHealthcareApplication.class, args);
    }
}
