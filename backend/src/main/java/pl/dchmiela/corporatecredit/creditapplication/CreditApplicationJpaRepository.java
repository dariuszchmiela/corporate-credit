package pl.dchmiela.corporatecredit.creditapplication;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditApplicationJpaRepository extends JpaRepository<CreditApplicationEntity, UUID> {
}
