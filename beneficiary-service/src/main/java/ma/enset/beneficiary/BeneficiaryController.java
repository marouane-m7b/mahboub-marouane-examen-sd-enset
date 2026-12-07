package ma.enset.beneficiary;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {
    private final CommandGateway commands;
    private final BeneficiaryRepository repository;

    BeneficiaryController(CommandGateway commands, BeneficiaryRepository repository) {
        this.commands = commands;
        this.repository = repository;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<Map<String, UUID>>> create(@Valid @RequestBody Request request) {
        UUID id = UUID.randomUUID();
        return commands.send(new CreateBeneficiary(id, request.lastName(), request.firstName(),
                request.rib(), request.type()))
            .thenApply(result -> ResponseEntity.accepted().body(Map.of("id", id)));
    }

    @GetMapping
    public List<BeneficiaryView> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<BeneficiaryView> get(@PathVariable UUID id) {
        return ResponseEntity.of(repository.findById(id));
    }

    public record Request(@NotBlank String lastName, @NotBlank String firstName,
                          @NotBlank @Pattern(regexp = "[0-9]{24}") String rib,
                          @NotNull PersonType type) {}
}
