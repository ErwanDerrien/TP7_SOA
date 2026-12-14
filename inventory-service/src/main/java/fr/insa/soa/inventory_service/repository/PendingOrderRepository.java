package fr.insa.soa.inventory_service.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.insa.soa.inventory_service.model.PendingOrder;

public interface PendingOrderRepository extends JpaRepository<PendingOrder, Long> {
	List<PendingOrder> findByProductId(Long productId);
}