package ma.enset.transfer;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static ma.enset.transfer.TransferMessages.TransferCreated;

@Entity
public class TransferView {
    @Id
    private UUID id;
    private UUID beneficiaryId;
    private String sourceRib;
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;
    private String description;
    private Instant date;
    @Enumerated(EnumType.STRING)
    private TransferType type;
    @Enumerated(EnumType.STRING)
    private TransferStatus status;

    protected TransferView() {}

    TransferView(TransferCreated event) {
        id = event.id();
        beneficiaryId = event.beneficiaryId();
        sourceRib = event.sourceRib();
        amount = event.amount();
        description = event.description();
        date = event.date();
        type = event.type();
        status = TransferStatus.PENDING;
    }

    void changeStatus(TransferStatus status) { this.status = status; }
    public UUID getId() { return id; }
    public UUID getBeneficiaryId() { return beneficiaryId; }
    public String getSourceRib() { return sourceRib; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public Instant getDate() { return date; }
    public TransferType getType() { return type; }
    public TransferStatus getStatus() { return status; }
}
