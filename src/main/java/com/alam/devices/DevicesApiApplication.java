package com.alam.devices;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(info = @Info(
		title = "Devices API",
		version = "v1",
		description = "REST API for creating, updating, fetching and deleting devices"
))
@SpringBootApplication
public class DevicesApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(DevicesApiApplication.class, args);
	}

}
