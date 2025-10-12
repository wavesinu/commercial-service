package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
}
