package com.ecommerce.service_registry_discovery;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

@SpringBootTest
class ServiceRegistryDiscoveryApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void beanValidationProviderIsAvailable() {
		assertThatNoException().isThrownBy(() -> {
			try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
				assertThat(factory.getValidator()).isNotNull();
			}
		});
	}

}
