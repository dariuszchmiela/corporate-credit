package pl.dchmiela.corporatecredit.creditapplication;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_application")
public class CreditApplicationEntity {

    @Id
    private UUID id;

    @Column(name = "company_name", nullable = false, length = 200)
    private String companyName;

    @Column(name = "tax_id", nullable = false, length = 10)
    private String taxId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private CreditCurrency currency;

    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "created_by", nullable = false, length = 100)
    private String createdBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_reason", length = 500)
    private String decisionReason;

    @Version
    @Column(nullable = false)
    private long version;

    protected CreditApplicationEntity() {
    }

    public CreditApplicationEntity(
            UUID id,
            String companyName,
            String taxId,
            BigDecimal amount,
            CreditCurrency currency,
            int termMonths,
            ApplicationStatus status,
            Instant createdAt,
            String createdBy,
            Instant decidedAt,
            String decisionReason,
            long version) {
        this.id = id;
        this.companyName = companyName;
        this.taxId = taxId;
        this.amount = amount;
        this.currency = currency;
        this.termMonths = termMonths;
        this.status = status;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.decidedAt = decidedAt;
        this.decisionReason = decisionReason;
        this.version = version;
    }

    public UUID getId() {
        return id;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getTaxId() {
        return taxId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public CreditCurrency getCurrency() {
        return currency;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public long getVersion() {
        return version;
    }
}
