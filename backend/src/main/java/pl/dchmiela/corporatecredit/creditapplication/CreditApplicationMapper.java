package pl.dchmiela.corporatecredit.creditapplication;

import org.springframework.stereotype.Component;

@Component
public class CreditApplicationMapper {

    public CreditApplicationEntity toEntity(CreditApplication application) {
        return new CreditApplicationEntity(
                application.id(),
                application.companyName(),
                application.taxId(),
                application.amount(),
                application.currency(),
                application.termMonths(),
                application.status(),
                application.createdAt(),
                application.decidedAt(),
                application.decisionReason(),
                application.version());
    }

    public CreditApplication toDomain(CreditApplicationEntity entity) {
        return new CreditApplication(
                entity.getId(),
                entity.getCompanyName(),
                entity.getTaxId(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getTermMonths(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getDecidedAt(),
                entity.getDecisionReason(),
                entity.getVersion());
    }
}
