package fr.insa.soa.order_service.controller;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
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
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import fr.insa.soa.order_service.model.CustomerOrder;
import fr.insa.soa.order_service.repository.OrderRepository;

@RestController
public class OrderController {

	private static final String CONFIRMEE = "CONFIRMEE";
	private static final String EN_ATTENTE = "EN_ATTENTE_APPROVISIONNEMENT";

	private final OrderRepository orderRepository;
	private final RestClient inventoryClient;

	public OrderController(OrderRepository orderRepository, RestClient inventoryClient) {
		this.orderRepository = orderRepository;
		this.inventoryClient = inventoryClient;
	}

	// ----- Gestion des commandes -----

	@GetMapping("/orders")
	public List<CustomerOrder> listOrders() {
		return orderRepository.findAll();
	}

	@GetMapping("/orders/{id}")
	public ResponseEntity<CustomerOrder> getOrder(@PathVariable Long id) {
		return orderRepository.findById(id).map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	@PostMapping("/orders")
	public ResponseEntity<?> createOrder(@RequestBody CustomerOrder order) {
		order.setId(null);
		try {
			// Vérifie le stock et le réserve en un appel : 200 = OK, 409 = insuffisant, 404 = produit inconnu
			inventoryClient.post()
					.uri("/products/{id}/reserve?quantity={q}", order.getProductId(), order.getQuantity())
					.retrieve().toBodilessEntity();
			order.setStatus(CONFIRMEE);
			return ResponseEntity.status(HttpStatus.CREATED).body(orderRepository.save(order));
		} catch (HttpClientErrorException.Conflict e) {
			order.setStatus(EN_ATTENTE);
			CustomerOrder saved = orderRepository.save(order);
			inventoryClient.post().uri("/pending-orders")
					.body(Map.of("orderId", saved.getId(), "productId", saved.getProductId(), "quantity",
							saved.getQuantity()))
					.retrieve().toBodilessEntity();
			return ResponseEntity.status(HttpStatus.CREATED).body(saved);
		} catch (HttpClientErrorException.NotFound e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Produit inconnu");
		} catch (ResourceAccessException e) {
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("InventoryService indisponible");
		}
	}

	@PutMapping("/orders/{id}")
	public ResponseEntity<CustomerOrder> updateOrder(@PathVariable Long id, @RequestBody CustomerOrder newOrder) {
		return orderRepository.findById(id).map(o -> {
			o.setCustomerId(newOrder.getCustomerId());
			o.setQuantity(newOrder.getQuantity());
			if (newOrder.getStatus() != null) {
				o.setStatus(newOrder.getStatus());
			}
			return ResponseEntity.ok(orderRepository.save(o));
		}).orElse(ResponseEntity.notFound().build());
	}

	@DeleteMapping("/orders/{id}")
	public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
		if (!orderRepository.existsById(id)) {
			return ResponseEntity.notFound().build();
		}
		orderRepository.deleteById(id);
		return ResponseEntity.noContent().build();
	}

	// ----- Vérification du stock (déléguée à InventoryService) -----

	@GetMapping("/stock/{productId}")
	public ResponseEntity<?> checkStock(@PathVariable Long productId, @RequestParam int quantity) {
		try {
			Map<String, Object> body = inventoryClient.get()
					.uri("/products/{id}/stock?quantity={q}", productId, quantity).retrieve()
					.body(new ParameterizedTypeReference<Map<String, Object>>() {
					});
			return ResponseEntity.ok(body);
		} catch (HttpClientErrorException.NotFound e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Produit inconnu");
		} catch (ResourceAccessException e) {
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("InventoryService indisponible");
		}
	}
}