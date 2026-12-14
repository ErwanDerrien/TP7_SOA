package fr.insa.soa.inventory_service.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.insa.soa.inventory_service.model.PendingOrder;
import fr.insa.soa.inventory_service.model.Product;
import fr.insa.soa.inventory_service.repository.PendingOrderRepository;
import fr.insa.soa.inventory_service.repository.ProductRepository;

@RestController
public class InventoryController {

	private final ProductRepository productRepository;
	private final PendingOrderRepository pendingOrderRepository;

	public InventoryController(ProductRepository productRepository, PendingOrderRepository pendingOrderRepository) {
		this.productRepository = productRepository;
		this.pendingOrderRepository = pendingOrderRepository;
	}

	// ----- Gestion du stock -----

	@GetMapping("/products")
	public List<Product> listProducts() {
		return productRepository.findAll();
	}

	@GetMapping("/products/{id}")
	public ResponseEntity<Product> getProduct(@PathVariable Long id) {
		return productRepository.findById(id).map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	@PostMapping("/products")
	public ResponseEntity<Product> addProduct(@RequestBody Product product) {
		product.setId(null);
		return ResponseEntity.status(HttpStatus.CREATED).body(productRepository.save(product));
	}

	@PutMapping("/products/{id}")
	public ResponseEntity<Product> updateProduct(@PathVariable Long id, @RequestBody Product newProduct) {
		return productRepository.findById(id).map(p -> {
			p.setName(newProduct.getName());
			p.setQuantity(newProduct.getQuantity());
			return ResponseEntity.ok(productRepository.save(p));
		}).orElse(ResponseEntity.notFound().build());
	}

	@DeleteMapping("/products/{id}")
	public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
		if (!productRepository.existsById(id)) {
			return ResponseEntity.notFound().build();
		}
		productRepository.deleteById(id);
		return ResponseEntity.noContent().build();
	}

	// ----- Vérification du stock -----

	@GetMapping("/products/{id}/stock")
	public ResponseEntity<Map<String, Object>> checkStock(@PathVariable Long id, @RequestParam int quantity) {
		return productRepository.findById(id).map(p -> {
			Map<String, Object> body = Map.of("productId", p.getId(), "requested", quantity, "available",
					p.getQuantity(), "sufficient", p.getQuantity() >= quantity);
			return ResponseEntity.ok(body);
		}).orElse(ResponseEntity.notFound().build());
	}

	// Réserve du stock (décrémente) : 409 si le stock est insuffisant
	@PostMapping("/products/{id}/reserve")
	public ResponseEntity<Product> reserve(@PathVariable Long id, @RequestParam int quantity) {
		Product p = productRepository.findById(id).orElse(null);
		if (p == null) {
			return ResponseEntity.notFound().build();
		}
		if (p.getQuantity() < quantity) {
			return ResponseEntity.status(HttpStatus.CONFLICT).build();
		}
		p.setQuantity(p.getQuantity() - quantity);
		return ResponseEntity.ok(productRepository.save(p));
	}

	// ----- Commandes en attente d'approvisionnement -----

	@PostMapping("/pending-orders")
	public ResponseEntity<PendingOrder> addPendingOrder(@RequestBody PendingOrder pendingOrder) {
		pendingOrder.setId(null);
		return ResponseEntity.status(HttpStatus.CREATED).body(pendingOrderRepository.save(pendingOrder));
	}

	@GetMapping("/pending-orders")
	public List<PendingOrder> listPendingOrders(@RequestParam(required = false) Long productId) {
		if (productId != null) {
			return pendingOrderRepository.findByProductId(productId);
		}
		return pendingOrderRepository.findAll();
	}
}