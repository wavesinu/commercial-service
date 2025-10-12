package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

}


