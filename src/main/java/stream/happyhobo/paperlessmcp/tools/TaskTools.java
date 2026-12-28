package stream.happyhobo.paperlessmcp.tools;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import stream.happyhobo.paperlessmcp.api.ApiTaskPage;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.model.PageInfo;
import stream.happyhobo.paperlessmcp.model.PagedResult;
import stream.happyhobo.paperlessmcp.model.TaskSummary;

/**
 * Background task status, used to follow document consumption.
 */
@Component
public class TaskTools {

	private static final Set<String> STATUSES = Set.of("pending", "started", "success", "failure", "revoked");

	private final PaperlessClient client;

	public TaskTools(PaperlessClient client) {
		this.client = client;
	}

	@McpTool(
			name = "pl_list_tasks",
			title = "List Paperless tasks",
			description = "List background tasks via GET /api/tasks/. Document uploads are consumed "
					+ "asynchronously: after pl_upload_document, poll this tool with the returned taskId until "
					+ "status is success or failure; relatedDocumentIds then holds the new document id(s). Paginated.",
			annotations = @McpTool.McpAnnotations(
					title = "List Paperless tasks",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public PagedResult<TaskSummary> listTasks(
			@McpToolParam(description = "Celery task UUID returned by pl_upload_document.", required = false)
					String taskId,
			@McpToolParam(description = "Filter by status: pending, started, success, failure or revoked.", required = false)
					String status,
			@McpToolParam(description = "Filter by task type, e.g. consume_file, train_classifier, sanity_check.", required = false)
					String taskType,
			@McpToolParam(description = "Page number, starting at 1. Default 1.", required = false) Integer page,
			@McpToolParam(description = "Results per page (1-100). Default 25.", required = false) Integer pageSize) {
		int requestedPage = Validation.page(page);
		int requestedPageSize = Validation.pageSize(pageSize);
		Map<String, Object> query = new LinkedHashMap<>();
		Validation.putIfNotBlank(query, "task_id", taskId);
		if (status != null && !status.isBlank()) {
			query.put("status", Validation.requireOneOf("status", status, STATUSES));
		}
		if (taskType != null && !taskType.isBlank()) {
			String type = taskType.strip();
			if (!type.matches("[a-z][a-z0-9_]*")) {
				throw new IllegalArgumentException("taskType must be a task type identifier such as consume_file");
			}
			query.put("task_type", type);
		}
		query.put("page", requestedPage);
		query.put("page_size", requestedPageSize);
		ApiTaskPage response = this.client.get("/api/tasks/", query, ApiTaskPage.class);
		List<TaskSummary> tasks = (response.results() == null) ? List.of()
				: response.results().stream().map(TaskSummary::from).toList();
		return PageInfo.toResult(response.count(), response.next(), response.previous(), tasks, requestedPage,
				requestedPageSize, "tasks");
	}

}
