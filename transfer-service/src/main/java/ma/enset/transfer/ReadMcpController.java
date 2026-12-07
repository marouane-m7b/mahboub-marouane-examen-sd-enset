package ma.enset.transfer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mcp")
public class ReadMcpController {
    private static final String TOOL = "list_transfers";
    private final TransferRepository repository;
    private final ObjectMapper json;

    ReadMcpController(TransferRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @PostMapping
    ResponseEntity<?> dispatch(@RequestBody JsonNode request) {
        JsonNode id = request.path("id");
        String method = request.path("method").asText();
        if (!"2.0".equals(request.path("jsonrpc").asText()) || method.isBlank()) {
            return ResponseEntity.ok(error(id, -32600, "Invalid Request"));
        }
        if (id.isMissingNode()) {
            return ResponseEntity.accepted().build();
        }
        Object result = switch (method) {
            case "initialize" -> Map.of("protocolVersion", "2025-03-26",
                "serverInfo", Map.of("name", "transfer-service", "version", "1.0"),
                "capabilities", Map.of("tools", Map.of()));
            case "ping" -> Map.of();
            case "tools/list" -> Map.of("tools", List.of(Map.of(
                "name", TOOL, "description", "Lists transfers",
                "inputSchema", Map.of("type", "object", "properties", Map.of()),
                "annotations", Map.of("readOnlyHint", true))));
            case "tools/call" -> TOOL.equals(request.path("params").path("name").asText())
                ? Map.of("content", List.of(Map.of("type", "text",
                    "text", json.valueToTree(repository.findAll().stream().map(row -> Map.of("id", row.getId(), "beneficiaryId", row.getBeneficiaryId(), "amount", row.getAmount(), "status", row.getStatus(), "type", row.getType())).toList()).toString())))
                : null;
            default -> null;
        };
        if (result == null) {
            boolean toolCall = "tools/call".equals(method);
            return ResponseEntity.ok(error(id, toolCall ? -32602 : -32601,
                toolCall ? "Unknown tool" : "Method not found"));
        }
        return ResponseEntity.ok(Map.of("jsonrpc", "2.0", "id", id, "result", result));
    }

    private Map<String, Object> error(JsonNode id, int code, String message) {
        return Map.of("jsonrpc", "2.0", "id", id.isMissingNode() ? json.nullNode() : id,
            "error", Map.of("code", code, "message", message));
    }
}
