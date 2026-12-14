package fr.insa.soa.order_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

	@Bean
	public RestClient inventoryClient(@Value("${inventory.url}") String inventoryUrl) {
		return RestClient.create(inventoryUrl);
	}
}