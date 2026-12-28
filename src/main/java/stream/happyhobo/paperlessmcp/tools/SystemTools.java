package stream.happyhobo.paperlessmcp.tools;

import java.util.Map;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

import stream.happyhobo.paperlessmcp.api.ApiSystemStatus;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.SystemStatusResponse;

/**
 * Connectivity and authentication diagnostics.
 */
@Component
public class SystemTools {

	private final PaperlessClient client;

	private final String baseUrl;

	public SystemTools(PaperlessClient client, PaperlessProperties properties) {
		this.client = client;
		this.baseUrl = properties.publicUrl();
	}

	@McpTool(
			name = "pl_system_status",
			title = "Paperless system status",
			description = "Check connectivity, API-token authentication and component health of the configured "
					+ "Paperless-ngx instance via GET /api/status/. Use this first when other tools fail.",
			annotations = @McpTool.McpAnnotations(
					title = "Paperless system status",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public SystemStatusResponse systemStatus() {
		ApiSystemStatus status = this.client.get("/api/status/", Map.of(), ApiSystemStatus.class);
		return SystemStatusResponse.from(this.baseUrl, status);
	}

}
