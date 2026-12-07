package ma.enset.chat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class McpReader {
    private static final String VERSION = "2025-03-26";
    private final RestClient http;
    private final ObjectMapper json;
    private final Map<String, String> urls;

    McpReader(ObjectMapper json, @Value("${mcp.beneficiaries.url}") String beneficiaries,
              @Value("${mcp.transfers.url}") String transfers) {
        this.json = json;
        urls = Map.of("beneficiaries", beneficiaries, "transfers", transfers);
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(6));
        http = RestClient.builder().requestFactory(factory).build();
    }

    JsonNode read(String resource) {
        String url = urls.get(resource);
        var init = request(url, "initialize", Map.of("protocolVersion", VERSION,
            "capabilities", Map.of(), "clientInfo", Map.of("name", "chat-bot-service", "version", "1.0")));
        if (!VERSION.equals(init.path("protocolVersion").asText())) {
            throw new IllegalStateException("Version MCP incompatible");
        }
        http.post().uri(url).header("MCP-Protocol-Version", VERSION)
            .header("Accept", "application/json, text/event-stream").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .body(Map.of("jsonrpc", "2.0", "method", "notifications/initialized"))
            .retrieve().toBodilessEntity();
        String tool = "list_" + resource;
        var tools = request(url, "tools/list", Map.of()).path("tools");
        for (JsonNode entry : tools) {
            if (tool.equals(entry.path("name").asText())) {
                var reply = request(url, "tools/call", Map.of("name", tool, "arguments", Map.of()));
                try {
                    return json.readTree(reply.path("content").path(0).path("text").asText());
                } catch (JsonProcessingException e) {
                    throw new IllegalStateException("Réponse MCP illisible", e);
                }
            }
        }
        throw new IllegalStateException("Outil MCP introuvable");
    }

    private JsonNode request(String url, String method, Map<String, ?> params) {
        JsonNode response = http.post().uri(url).header("MCP-Protocol-Version", VERSION)
            .header("Accept", "application/json, text/event-stream").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .body(Map.of("jsonrpc", "2.0", "id", 1, "method", method, "params", params))
            .retrieve().body(JsonNode.class);
        if (response == null || !response.has("result")) {
            throw new IllegalStateException("Échec MCP: " + method);
        }
        return response.get("result");
    }
}
