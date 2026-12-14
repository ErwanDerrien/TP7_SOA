package fr.insa.soa.inventory_service.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import fr.insa.soa.inventory_service.model.Product;
import fr.insa.soa.inventory_service.repository.ProductRepository;

@Component
public class DataLoader implements CommandLineRunner {

	private final ProductRepository productRepository;

	public DataLoader(ProductRepository productRepository) {
		this.productRepository = productRepository;
	}

	@Override
	public void run(String... args) {
		productRepository.save(new Product("Clavier", 10));
		productRepository.save(new Product("Souris", 0));
	}
}