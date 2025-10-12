package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

}
