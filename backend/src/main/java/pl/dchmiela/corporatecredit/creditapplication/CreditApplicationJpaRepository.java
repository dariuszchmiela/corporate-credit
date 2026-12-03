package pl.dchmiela.corporatecredit.creditapplication;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditApplicationJpaRepository extends JpaRepository<CreditApplicationEntity, UUID> {

    Page<CreditApplicationEntity> findByStatus(ApplicationStatus status, Pageable pageable);
}
