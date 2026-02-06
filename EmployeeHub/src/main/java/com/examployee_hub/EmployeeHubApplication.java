package com.examployee_hub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class EmployeeHubApplication {

	public static void main(String[] args) {
		SpringApplication.run(EmployeeHubApplication.class, args);
	}

}
