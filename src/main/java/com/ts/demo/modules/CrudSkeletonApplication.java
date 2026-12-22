package com.ts.demo.modules;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class CrudSkeletonApplication {

    public static void main(String[] args) {
        SpringApplication.run(CrudSkeletonApplication.class, args);
    }
}
