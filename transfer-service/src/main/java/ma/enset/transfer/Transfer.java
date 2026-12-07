package ma.enset.transfer;

import java.math.BigDecimal;
import java.util.UUID;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static ma.enset.transfer.TransferMessages.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class Transfer {
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("100");
    private static final BigDecimal SIMULATED_BALANCE = new BigDecimal("10000");

    @AggregateIdentifier
    private UUID id;
    private TransferStatus status;

    protected Transfer() {}

    @CommandHandler
    public Transfer(CreateTransfer command) {
        if (command.amount() == null || command.amount().compareTo(MIN_AMOUNT) <= 0) {
            throw new IllegalArgumentException("Le montant doit dépasser 100 DH.");
        }
        if (!hasSufficientBalance(command.sourceRib(), command.amount())) {
            throw new IllegalArgumentException("Solde insuffisant.");
        }
        apply(new TransferCreated(command.id(), command.beneficiaryId(), command.sourceRib(),
            command.amount(), command.description(), command.date(), command.type()));
    }

    @CommandHandler
    public void handle(ChangeStatus command) {
        if (status != TransferStatus.PENDING || command.status() == null
                || command.status() == TransferStatus.PENDING) {
            throw new IllegalStateException("Transition de statut interdite.");
        }
        apply(new StatusChanged(id, command.status()));
    }

    @EventSourcingHandler
    void on(TransferCreated event) {
        id = event.id();
        status = TransferStatus.PENDING;
    }

    @EventSourcingHandler
    void on(StatusChanged event) {
        status = event.status();
    }

    private boolean hasSufficientBalance(String sourceRib, BigDecimal amount) {
        return sourceRib != null && sourceRib.matches("[0-9]{24}")
            && amount.compareTo(SIMULATED_BALANCE) <= 0;
    }
}
