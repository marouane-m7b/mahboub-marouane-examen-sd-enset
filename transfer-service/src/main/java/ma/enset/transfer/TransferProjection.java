package ma.enset.transfer;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static ma.enset.transfer.TransferMessages.*;

@Component
@ProcessingGroup("transfer-projection")
public class TransferProjection {
    private final TransferRepository repository;

    TransferProjection(TransferRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(TransferCreated event) {
        if (!repository.existsById(event.id())) {
            repository.save(new TransferView(event));
        }
    }

    @EventHandler
    @Transactional
    public void on(StatusChanged event) {
        repository.findById(event.id()).orElseThrow().changeStatus(event.status());
    }
}
