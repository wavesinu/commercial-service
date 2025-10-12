package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

}


