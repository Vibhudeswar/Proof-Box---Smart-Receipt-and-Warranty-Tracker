package com.proofbox;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ProofBoxApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProofBoxApplication.class, args);
    }
}
