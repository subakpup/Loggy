package com.c208.loggy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class LoggyApplication {

	public static void main(String[] args) {
		SpringApplication.run(LoggyApplication.class, args);
	}

}