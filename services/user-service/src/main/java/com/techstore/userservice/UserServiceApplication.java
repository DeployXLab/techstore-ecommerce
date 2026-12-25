package com.techstore.userservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * TechStore user-service: registration, login, profile and addresses.
 * Extracted from the monolithic backend as Member 1's microservice.
 * Issues the JWT (subject = email, claims: userId, roles) that the
 * other services verify with the shared JWT_SECRET.
 */
@SpringBootApplication
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
