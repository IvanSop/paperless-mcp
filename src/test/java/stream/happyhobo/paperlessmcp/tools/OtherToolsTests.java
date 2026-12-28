package stream.happyhobo.paperlessmcp.tools;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import stream.happyhobo.paperlessmcp.StubPaperlessServer;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.PagedResult;
import stream.happyhobo.paperlessmcp.model.SearchResult;
import stream.happyhobo.paperlessmcp.model.SystemStatusResponse;
import stream.happyhobo.paperlessmcp.model.TaskSummary;

import static org.assertj.core.api.Assertions.assertThat;

class OtherToolsTests {

	private StubPaperlessServer server;

	@AfterEach
	void stopServer() {
		if (this.server != null) {
			this.server.close();
		}
	}

	@Test
	void reportsSystemStatus() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/status/", """
				{
				  "pngx_version": "2.20.0", "server_os": "Linux", "install_type": "docker",
				  "storage": {"total": 100, "available": 40},
				  "database": {"type": "postgresql", "url": "postgres://x", "status": "OK", "error": "",
				    "migration_status": {"latest_migration": "m1", "unapplied_migrations": []}},
				  "tasks": {"redis_url": "redis://x", "redis_status": "OK", "redis_error": "", "celery_status": "OK",
				    "summary": {"days": 30, "total_count": 5, "pending_count": 1, "success_count": 4, "failure_count": 0}},
				  "index": {"status": "OK", "error": "", "last_modified": "2024-01-01T00:00:00Z"},
				  "classifier": {"status": "OK", "error": "", "last_trained": "2024-01-01T00:00:00Z"},
				  "sanity_check": {"status": "OK", "error": "", "last_run": "2024-01-01T00:00:00Z"}
				}
				""");
		PaperlessProperties properties = new PaperlessProperties(this.server.url(),
				"https://paperless.example.com", "test-token", null, null);
		SystemTools tools = new SystemTools(this.server.client(), properties);

		SystemStatusResponse status = tools.systemStatus();

		assertThat(status.version()).isEqualTo("2.20.0");
		assertThat(status.url()).isEqualTo("https://paperless.example.com");
		assertThat(status.storage().available()).isEqualTo(40);
		assertThat(status.database().status()).isEqualTo("OK");
		assertThat(status.tasks().celeryStatus()).isEqualTo("OK");
		assertThat(status.index().status()).isEqualTo("OK");
	}

	@Test
	void performsGlobalSearch() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/search/", """
				{
				  "total": 1,
				  "documents": [{"id": 1, "title": "Invoice", "content": "x", "tags": [1]}],
				  "tags": [{"id": 1, "name": "finance", "slug": "finance", "document_count": 1, "children": []}],
				  "correspondents": [{"id": 2, "name": "Acme", "slug": "acme", "document_count": 1}],
				  "document_types": [{"id": 3, "name": "Receipt", "slug": "receipt", "document_count": 1}],
				  "storage_paths": [{"id": 4, "name": "Receipts", "path": "{{created_year}}/Receipts", "slug": "receipts", "document_count": 1}],
				  "saved_views": [], "users": [], "groups": [], "mail_rules": [], "mail_accounts": [],
				  "workflows": [], "custom_fields": []
				}
				""");
		PaperlessProperties properties = new PaperlessProperties(this.server.url(),
				"https://paperless.example.com", "test-token", null, null);
		SearchTools tools = new SearchTools(this.server.client(), properties);

		SearchResult result = tools.search("invoice", true);

		assertThat(result.documents()).hasSize(1);
		assertThat(result.documents().get(0).title()).isEqualTo("Invoice");
		assertThat(result.documents().get(0).url())
			.isEqualTo("https://paperless.example.com/documents/1/details");
		assertThat(result.tags()).hasSize(1);
		assertThat(result.correspondents()).hasSize(1);
		assertThat(result.documentTypes()).hasSize(1);
		assertThat(result.storagePaths()).hasSize(1);
		assertThat(result.message()).contains("not paginated");
		String decoded = URLDecoder.decode(this.server.lastRequest.get().rawQuery(), StandardCharsets.UTF_8);
		assertThat(decoded).contains("query=invoice").contains("db_only=true");
	}

	@Test
	void listsTasksAndFiltersById() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/tasks/", """
				{"count": 1, "next": null, "previous": null, "results": [
				  {"id": 12, "task_id": "task-123", "task_type": "consume_file", "trigger_source": "api_upload",
				   "status": "success", "date_created": "2024-01-01T00:00:00Z", "date_started": "2024-01-01T00:00:01Z",
				   "date_done": "2024-01-01T00:00:02Z", "duration_seconds": 1.0, "wait_time_seconds": 1.0,
				   "related_document_ids": [55], "acknowledged": false, "result_data": {"detail": "ok"}}
				]}
				""");
		TaskTools tools = new TaskTools(this.server.client());

		PagedResult<TaskSummary> result = tools.listTasks("task-123", "success", "consume_file", 1, 25);

		assertThat(result.results()).hasSize(1);
		assertThat(result.results().get(0).taskId()).isEqualTo("task-123");
		assertThat(result.results().get(0).relatedDocumentIds()).containsExactly(55);
		assertThat(result.pagination().message()).contains("This is the last page.");
		String decoded = URLDecoder.decode(this.server.lastRequest.get().rawQuery(), StandardCharsets.UTF_8);
		assertThat(decoded).contains("task_id=task-123").contains("status=success")
			.contains("task_type=consume_file")
			.contains("page=1")
			.contains("page_size=25");
	}

	@Test
	void publicUrlDefaultsToApiUrlAndDropsTrailingSlash() {
		PaperlessProperties fallback = new PaperlessProperties("https://internal.example/", null, "token",
				null, null);
		assertThat(fallback.publicUrl()).isEqualTo("https://internal.example");

		PaperlessProperties explicit = new PaperlessProperties("http://internal:8000/",
				" https://paperless.example.com/ ", "token", null, null);
		assertThat(explicit.publicUrl()).isEqualTo("https://paperless.example.com");
	}

}
