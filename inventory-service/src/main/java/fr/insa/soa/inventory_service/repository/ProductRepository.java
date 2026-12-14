package fr.insa.soa.inventory_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.insa.soa.inventory_service.model.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {
}