package ma.enset.chat;

import com.fasterxml.jackson.databind.JsonNode;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chat")
class ChatController {
    private final McpReader reader;
    private final ChatModel model;

    ChatController(McpReader reader, ChatModel model) {
        this.reader = reader;
        this.model = model;
    }

    @PostMapping
    Reply chat(@RequestBody Message request) {
        String message = request.message();
        if (message == null || message.isBlank() || message.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message invalide");
        }
        String normalized = Normalizer.normalize(message.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "");
        boolean beneficiaries = normalized.matches("(?s).*(beneficiair|beneficiar).*");
        boolean transfers = normalized.matches("(?s).*(virement|transfert|transfer).*");
        if (!beneficiaries && !transfers) {
            return new Reply("Demandez la liste ou le nombre des bénéficiaires ou des virements.", Map.of());
        }

        try {
            var data = new java.util.LinkedHashMap<String, JsonNode>();
            if (beneficiaries) data.put("beneficiaries", reader.read("beneficiaries"));
            if (transfers) data.put("transfers", reader.read("transfers"));
            String summary = data.entrySet().stream()
                .map(e -> e.getValue().size() + ("beneficiaries".equals(e.getKey()) ? " bénéficiaire(s)" : " virement(s)"))
                .collect(java.util.stream.Collectors.joining(" et "));
            String answer = model.answer(message, data, "Résultat de la consultation : " + summary + ".");
            return new Reply(answer, data);
        } catch (RestClientException | IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Consultation temporairement indisponible", ex);
        }
    }

    record Message(String message) {}
    record Reply(String answer, Map<String, JsonNode> data) {}
}
