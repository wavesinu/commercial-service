package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.Cart;

public interface CartRepository extends JpaRepository<Cart, Long> {

}


