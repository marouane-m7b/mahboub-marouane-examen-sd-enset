package ma.enset.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class TransferMessages {
    private TransferMessages() {}

    public record CreateTransfer(UUID id, UUID beneficiaryId, String sourceRib, BigDecimal amount,
                                 String description, Instant date, TransferType type) {}
    public record ChangeStatus(@TargetAggregateIdentifier UUID id, TransferStatus status) {}
    public record TransferCreated(UUID id, UUID beneficiaryId, String sourceRib, BigDecimal amount,
                                  String description, Instant date, TransferType type) {}
    public record StatusChanged(UUID id, TransferStatus status) {}
}
