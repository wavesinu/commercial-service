package ourwavelets.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ourwavelets.demo.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

}


