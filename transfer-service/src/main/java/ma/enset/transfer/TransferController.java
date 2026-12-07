package ma.enset.transfer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static ma.enset.transfer.TransferMessages.*;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {
    private final CommandGateway commands;
    private final TransferRepository repository;

    TransferController(CommandGateway commands, TransferRepository repository) {
        this.commands = commands;
        this.repository = repository;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<Map<String, UUID>>> create(@Valid @RequestBody Request request) {
        UUID id = UUID.randomUUID();
        return commands.send(new CreateTransfer(id, request.beneficiaryId(), request.sourceRib(),
                request.amount(), request.description(), Instant.now(), request.type()))
            .thenApply(result -> ResponseEntity.accepted().body(Map.of("id", id)));
    }

    @PatchMapping("/{id}/status")
    public CompletableFuture<ResponseEntity<Void>> changeStatus(@PathVariable UUID id,
                                                               @Valid @RequestBody StatusRequest request) {
        return commands.send(new ChangeStatus(id, request.status()))
            .thenApply(result -> ResponseEntity.accepted().build());
    }

    @GetMapping
    public List<TransferView> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransferView> get(@PathVariable UUID id) {
        return ResponseEntity.of(repository.findById(id));
    }

    @ExceptionHandler(CommandExecutionException.class)
    public ResponseEntity<Map<String, String>> commandError(CommandExecutionException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    public record Request(@NotNull UUID beneficiaryId, @NotBlank @Pattern(regexp = "[0-9]{24}") String sourceRib,
                          @NotNull @DecimalMin(value = "100", inclusive = false)
                          @Digits(integer = 12, fraction = 2) BigDecimal amount,
                          @Size(max = 255) String description, @NotNull TransferType type) {}
    public record StatusRequest(@NotNull TransferStatus status) {}
}
