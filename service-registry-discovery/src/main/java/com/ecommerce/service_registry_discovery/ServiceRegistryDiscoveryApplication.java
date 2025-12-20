package com.ecommerce.service_registry_discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer // This turns the app into a Registry Server
public class ServiceRegistryDiscoveryApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServiceRegistryDiscoveryApplication.class, args);
	}

}
