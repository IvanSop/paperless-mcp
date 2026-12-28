package stream.happyhobo.paperlessmcp.tools;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import stream.happyhobo.paperlessmcp.api.ApiSearchResult;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.SearchResult;

/**
 * Global search across documents and taxonomies.
 */
@Component
public class SearchTools {

	private final PaperlessClient client;

	private final String publicUrl;

	public SearchTools(PaperlessClient client, PaperlessProperties properties) {
		this.client = client;
		this.publicUrl = properties.publicUrl();
	}

	@McpTool(
			name = "pl_search",
			title = "Search Paperless",
			description = "Global search via GET /api/search/?query=... across documents, tags, correspondents, "
					+ "document types and storage paths. This endpoint is not paginated; use pl_list_documents "
					+ "for paginated full-text document search with filters.",
			annotations = @McpTool.McpAnnotations(
					title = "Search Paperless",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public SearchResult search(
			@McpToolParam(description = "Search query", required = true) String query,
			@McpToolParam(description = "Search only the database (db_only=true) instead of full-text search.", required = false)
					Boolean dbOnly) {
		String text = Validation.requireNonBlank(query, "query");
		Map<String, Object> queryParams = new LinkedHashMap<>();
		queryParams.put("query", text);
		Validation.putIfNotNull(queryParams, "db_only", dbOnly);
		ApiSearchResult result = this.client.get("/api/search/", queryParams, ApiSearchResult.class);
		return SearchResult.from(result, this.publicUrl);
	}

}
