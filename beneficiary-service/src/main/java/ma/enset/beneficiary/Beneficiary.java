package ma.enset.beneficiary;

import java.util.UUID;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class Beneficiary {
    @AggregateIdentifier
    private UUID id;

    protected Beneficiary() {}

    @CommandHandler
    public Beneficiary(CreateBeneficiary command) {
        if (!isValidRib(command.rib())) {
            throw new IllegalArgumentException("Le RIB doit contenir exactement 24 chiffres.");
        }
        apply(new BeneficiaryCreated(command.id(), command.lastName(), command.firstName(),
            command.rib(), command.type()));
    }

    @EventSourcingHandler
    void on(BeneficiaryCreated event) {
        id = event.id();
    }

    private boolean isValidRib(String rib) {
        return rib != null && rib.matches("[0-9]{24}");
    }
}
