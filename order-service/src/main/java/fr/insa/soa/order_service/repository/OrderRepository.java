package fr.insa.soa.order_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.insa.soa.order_service.model.CustomerOrder;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
}