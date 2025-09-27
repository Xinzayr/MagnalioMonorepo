package virtuz.rush.magnalio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import virtuz.rush.magnalio.domain.Payment;

import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
}
