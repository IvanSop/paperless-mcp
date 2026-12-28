package stream.happyhobo.paperlessmcp.tools;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import stream.happyhobo.paperlessmcp.api.ApiCorrespondent;
import stream.happyhobo.paperlessmcp.api.ApiCorrespondentPage;
import stream.happyhobo.paperlessmcp.api.ApiDocumentTypePage;
import stream.happyhobo.paperlessmcp.api.ApiTag;
import stream.happyhobo.paperlessmcp.api.ApiTagPage;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.model.CorrespondentSummary;
import stream.happyhobo.paperlessmcp.model.DocumentTypeSummary;
import stream.happyhobo.paperlessmcp.model.PageInfo;
import stream.happyhobo.paperlessmcp.model.PagedResult;
import stream.happyhobo.paperlessmcp.model.TagSummary;

/**
 * Tags, correspondents and document types lookups plus tag creation.
 */
@Component
public class TaxonomyTools {

	private final PaperlessClient client;

	public TaxonomyTools(PaperlessClient client) {
		this.client = client;
	}

	@McpTool(
			name = "pl_list_tags",
			title = "List Paperless tags",
			description = "List and search tags via GET /api/tags/. Use tag ids in pl_list_documents and "
					+ "pl_upload_document, or tag names in pl_tag_document. Paginated.",
			annotations = @McpTool.McpAnnotations(
					title = "List Paperless tags",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public PagedResult<TagSummary> listTags(
			@McpToolParam(description = "Filter by tag name substring.", required = false)
					String nameContains,
			@McpToolParam(description = "Sort field, e.g. 'name', '-name', 'document_count', '-document_count'.", required = false)
					String ordering,
			@McpToolParam(description = "Page number, starting at 1. Default 1.", required = false) Integer page,
			@McpToolParam(description = "Results per page (1-100). Default 25.", required = false) Integer pageSize) {
		int requestedPage = Validation.page(page);
		int requestedPageSize = Validation.pageSize(pageSize);
		Map<String, Object> query = new LinkedHashMap<>();
		Validation.putIfNotBlank(query, "name__icontains", nameContains);
		Validation.putIfNotBlank(query, "ordering", Validation.ordering(ordering));
		query.put("page", requestedPage);
		query.put("page_size", requestedPageSize);
		ApiTagPage response = this.client.get("/api/tags/", query, ApiTagPage.class);
		List<TagSummary> tags = (response.results() == null) ? List.of()
				: response.results().stream().map(TagSummary::from).toList();
		return PageInfo.toResult(response.count(), response.next(), response.previous(), tags, requestedPage,
				requestedPageSize, "tags");
	}

	@McpTool(
			name = "pl_list_correspondents",
			title = "List Paperless correspondents",
			description = "List and search correspondents via GET /api/correspondents/. Use returned ids to "
					+ "filter documents or set the correspondent on upload. Paginated.",
			annotations = @McpTool.McpAnnotations(
					title = "List Paperless correspondents",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public PagedResult<CorrespondentSummary> listCorrespondents(
			@McpToolParam(description = "Filter by correspondent name substring.", required = false)
					String nameContains,
			@McpToolParam(description = "Sort field, e.g. 'name', '-name', 'document_count'.", required = false)
					String ordering,
			@McpToolParam(description = "Page number, starting at 1. Default 1.", required = false) Integer page,
			@McpToolParam(description = "Results per page (1-100). Default 25.", required = false) Integer pageSize) {
		int requestedPage = Validation.page(page);
		int requestedPageSize = Validation.pageSize(pageSize);
		Map<String, Object> query = new LinkedHashMap<>();
		Validation.putIfNotBlank(query, "name__icontains", nameContains);
		Validation.putIfNotBlank(query, "ordering", Validation.ordering(ordering));
		query.put("page", requestedPage);
		query.put("page_size", requestedPageSize);
		ApiCorrespondentPage response = this.client.get("/api/correspondents/", query, ApiCorrespondentPage.class);
		List<CorrespondentSummary> correspondents = (response.results() == null) ? List.of()
				: response.results().stream().map(CorrespondentSummary::from).toList();
		return PageInfo.toResult(response.count(), response.next(), response.previous(), correspondents,
				requestedPage, requestedPageSize, "correspondents");
	}

	@McpTool(
			name = "pl_list_document_types",
			title = "List Paperless document types",
			description = "List and search document types via GET /api/document_types/. Use returned ids to "
					+ "filter documents or set the document type on upload. Paginated.",
			annotations = @McpTool.McpAnnotations(
					title = "List Paperless document types",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public PagedResult<DocumentTypeSummary> listDocumentTypes(
			@McpToolParam(description = "Filter by document type name substring.", required = false)
					String nameContains,
			@McpToolParam(description = "Sort field, e.g. 'name', '-name', 'document_count'.", required = false)
					String ordering,
			@McpToolParam(description = "Page number, starting at 1. Default 1.", required = false) Integer page,
			@McpToolParam(description = "Results per page (1-100). Default 25.", required = false) Integer pageSize) {
		int requestedPage = Validation.page(page);
		int requestedPageSize = Validation.pageSize(pageSize);
		Map<String, Object> query = new LinkedHashMap<>();
		Validation.putIfNotBlank(query, "name__icontains", nameContains);
		Validation.putIfNotBlank(query, "ordering", Validation.ordering(ordering));
		query.put("page", requestedPage);
		query.put("page_size", requestedPageSize);
		ApiDocumentTypePage response = this.client.get("/api/document_types/", query, ApiDocumentTypePage.class);
		List<DocumentTypeSummary> types = (response.results() == null) ? List.of()
				: response.results().stream().map(DocumentTypeSummary::from).toList();
		return PageInfo.toResult(response.count(), response.next(), response.previous(), types, requestedPage,
				requestedPageSize, "document types");
	}

	@McpTool(
			name = "pl_create_tag",
			title = "Create Paperless tag",
			description = "Create a tag via POST /api/tags/. Check pl_list_tags first to avoid creating a "
					+ "duplicate; names are unique per owner. Only creates a tag; never deletes anything.",
			annotations = @McpTool.McpAnnotations(
					title = "Create Paperless tag",
					readOnlyHint = false,
					destructiveHint = false,
					idempotentHint = false,
					openWorldHint = false))
	public TagSummary createTag(
			@McpToolParam(description = "Tag name", required = true) String name,
			@McpToolParam(description = "Optional tag colour as #rrggbb.", required = false) String color,
			@McpToolParam(description = "Optional parent tag id.", required = false) Integer parentId,
			@McpToolParam(description = "Mark as an inbox tag for newly consumed documents.", required = false)
					Boolean isInboxTag,
			@McpToolParam(description = "Optional matching pattern used by Paperless auto-tagging.", required = false)
					String match,
			@McpToolParam(description = "Optional matching algorithm: 0 none, 1 any word, 2 all words, 3 exact, 4 regex, 5 fuzzy, 6 automatic.", required = false)
					Integer matchingAlgorithm) {
		String tagName = Validation.requireNonBlank(name, "name");
		if (tagName.length() > 128) {
			throw new IllegalArgumentException("name must be at most 128 characters");
		}
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("name", tagName);
		Validation.putIfNotBlank(body, "color", color);
		if (parentId != null) {
			body.put("parent", Validation.requirePositiveId(parentId, "parentId"));
		}
		Validation.putIfNotNull(body, "is_inbox_tag", isInboxTag);
		String pattern = Validation.trimToNull(match);
		if (pattern != null) {
			if (pattern.length() > 256) {
				throw new IllegalArgumentException("match must be at most 256 characters");
			}
			body.put("match", pattern);
		}
		if (matchingAlgorithm != null) {
			if (matchingAlgorithm < 0 || matchingAlgorithm > 6) {
				throw new IllegalArgumentException("matchingAlgorithm must be between 0 and 6");
			}
			body.put("matching_algorithm", matchingAlgorithm);
		}
		ApiTag tag = this.client.post("/api/tags/", Map.of(), body, ApiTag.class);
		return TagSummary.from(tag);
	}

}
