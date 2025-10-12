package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

}
