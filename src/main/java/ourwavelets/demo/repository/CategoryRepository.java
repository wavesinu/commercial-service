package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

}


