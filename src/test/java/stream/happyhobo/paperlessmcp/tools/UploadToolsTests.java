package stream.happyhobo.paperlessmcp.tools;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import stream.happyhobo.paperlessmcp.StubPaperlessServer;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.TagDocumentResult;
import stream.happyhobo.paperlessmcp.model.UploadResult;
import stream.happyhobo.paperlessmcp.service.TagResolver;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UploadToolsTests {

	private static final String TAG_PAGE_WITH_EXISTING = """
			{"count": 1, "next": null, "previous": null, "results": [
			  {"id": 7, "name": "Existing", "slug": "existing", "document_count": 1, "children": []}
			]}
			""";

	private static final String NO_TAGS = """
			{"count": 0, "next": null, "previous": null, "results": []}
			""";

	private static final String DOCUMENT_5_TAGS_1 = """
			{"id": 5, "title": "Doc", "content": "x", "tags": [1], "notes": [], "custom_fields": []}
			""";

	private static final String DOCUMENT_5_TAGS_1_7 = """
			{"id": 5, "title": "Doc", "content": "x", "tags": [1, 7], "notes": [], "custom_fields": []}
			""";

	private StubPaperlessServer server;

	@AfterEach
	void stopServer() {
		if (this.server != null) {
			this.server.close();
		}
	}

	@Test
	void uploadsMultipartWithMetadataAndTagsWithoutWaiting() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.on("GET", "/api/tags/", request -> {
			String query = URLDecoder.decode(request.rawQuery(), StandardCharsets.UTF_8);
			return StubPaperlessServer.Response.json(
					query.contains("name__iexact=Existing") ? TAG_PAGE_WITH_EXISTING : NO_TAGS);
		});
		this.server.onJson("POST", "/api/documents/post_document/", "\"task-abc\"");
		UploadTools tools = tools();

		String base64 = Base64.getEncoder().encodeToString("hello pdf".getBytes(StandardCharsets.UTF_8));
		UploadResult result = tools.uploadDocument(base64, "test.pdf", null, "Test Title", "2024-05-01", 2, 4, 5,
				List.of("Existing"), List.of(3), false, 9L, 0);

		assertThat(result.taskId()).isEqualTo("task-abc");
		assertThat(result.status()).isEqualTo("submitted");
		assertThat(result.documentIds()).isEmpty();
		assertThat(result.message()).contains("pl_list_tasks").contains("task-abc");

		StubPaperlessServer.Request upload = this.server.lastRequest.get();
		assertThat(upload.header("Authorization")).isEqualTo("Token test-token");
		assertThat(upload.header("Content-Type")).startsWith("multipart/form-data;").contains("boundary=");
		String body = upload.bodyText();
		assertThat(body).contains("name=\"document\"; filename=\"test.pdf\"");
		assertThat(body).contains("hello pdf");
		assertThat(body).contains("name=\"title\"").contains("Test Title");
		assertThat(body).contains("name=\"created\"").contains("2024-05-01");
		assertThat(body).contains("name=\"correspondent\"").contains("2");
		assertThat(body).contains("name=\"document_type\"").contains("4");
		assertThat(body).contains("name=\"storage_path\"").contains("5");
		assertThat(body).contains("name=\"archive_serial_number\"").contains("9");
		assertThat(countOccurrences(body, "name=\"tags\"")).isEqualTo(2);
		assertThat(body).contains("7").contains("3");
	}

	@Test
	void waitsForConsumptionAndReturnsNewDocument() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.on("GET", "/api/tags/", request -> StubPaperlessServer.Response.json(NO_TAGS));
		this.server.onJson("POST", "/api/tags/", 201, """
				{"id": 8, "name": "NewTag", "slug": "newtag", "document_count": 0, "children": []}
				""");
		this.server.onJson("POST", "/api/documents/post_document/", "\"task-wait\"");
		AtomicReference<String> taskQuery = new AtomicReference<>();
		this.server.on("GET", "/api/tasks/", request -> {
			taskQuery.set(URLDecoder.decode(request.rawQuery(), StandardCharsets.UTF_8));
			return StubPaperlessServer.Response.json("""
					{"count": 1, "next": null, "previous": null, "results": [
					  {"id": 1, "task_id": "task-wait", "task_type": "consume_file", "status": "success",
					   "related_document_ids": [55], "result_data": {"detail": "ok"}}
					]}
					""");
		});
		this.server.onJson("GET", "/api/documents/55/", """
				{"id": 55, "title": "New document", "content": "x", "tags": [8], "notes": [], "custom_fields": []}
				""");
		UploadTools tools = tools();

		String base64 = Base64.getEncoder().encodeToString("new bytes".getBytes(StandardCharsets.UTF_8));
		UploadResult result = tools.uploadDocument(base64, "new.pdf", null, null, null, null, null, null,
				List.of("NewTag"), null, true, null, 2);

		assertThat(result.taskId()).isEqualTo("task-wait");
		assertThat(result.status()).isEqualTo("success");
		assertThat(result.documentIds()).containsExactly(55);
		assertThat(result.document()).isNotNull();
		assertThat(result.document().id()).isEqualTo(55);
		assertThat(result.document().url())
			.isEqualTo("https://paperless.example.com/documents/55/details");
		assertThat(result.message()).contains("New document id(s): [55]").contains("Created tags: [NewTag]");

		assertThat(taskQuery.get()).contains("task_id=task-wait");
	}

	@Test
	void supportsFilePathWithDefaultFilename(@TempDir Path tempDir) throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("POST", "/api/documents/post_document/", "\"task-file\"");
		Path file = tempDir.resolve("scan.pdf");
		Files.writeString(file, "file bytes");
		UploadTools tools = tools();

		UploadResult result = tools.uploadDocument(null, null, file.toString(), null, null, null, null, null,
				null, null, null, null, 0);

		assertThat(result.taskId()).isEqualTo("task-file");
		String body = this.server.lastRequest.get().bodyText();
		assertThat(body).contains("name=\"document\"; filename=\"scan.pdf\"").contains("file bytes");
	}

	@Test
	void validatesUploadInputs() throws Exception {
		this.server = new StubPaperlessServer();
		UploadTools tools = tools();

		assertThatThrownBy(() -> tools.uploadDocument("aGVsbG8=", "a.pdf", "/tmp/other.pdf", null, null, null,
				null, null, null, null, null, null, 0))
			.hasMessage("Provide either contentBase64 or filePath, not both");
		assertThatThrownBy(() -> tools.uploadDocument("aGVsbG8=", null, null, null, null, null, null, null,
				null, null, null, null, 0))
			.hasMessage("filename is required when uploading from contentBase64");
		assertThatThrownBy(() -> tools.uploadDocument("!!!", "a.pdf", null, null, null, null, null, null, null,
				null, null, null, 0))
			.hasMessage("contentBase64 is not valid base64");
		assertThatThrownBy(() -> tools.uploadDocument("aGVsbG8=", "a.pdf", null, null, null, null, null, null,
				null, null, null, null, 31))
			.hasMessage("waitSeconds must be between 0 and 30");
	}

	@Test
	void tagsDocumentByMergingExistingTags() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.on("GET", "/api/tags/", request -> {
			String query = URLDecoder.decode(request.rawQuery(), StandardCharsets.UTF_8);
			return StubPaperlessServer.Response.json(
					query.contains("name__iexact=existing") ? TAG_PAGE_WITH_EXISTING : NO_TAGS);
		});
		this.server.onJson("GET", "/api/documents/5/", DOCUMENT_5_TAGS_1);
		this.server.onJson("PATCH", "/api/documents/5/", DOCUMENT_5_TAGS_1_7);
		UploadTools tools = tools();

		TagDocumentResult result = tools.tagDocument(5, List.of("existing"), null, false);

		assertThat(result.addedTagIds()).containsExactly(7);
		assertThat(result.document().tagIds()).containsExactly(1, 7);
		assertThat(result.document().url())
			.isEqualTo("https://paperless.example.com/documents/5/details");
		assertThat(result.message()).contains("Added tag ids [7]").contains("[1, 7]");
		var patchBody = JsonMapper.builder().build().readTree(this.server.lastRequest.get().bodyText());
		assertThat(patchBody.get("tags").toString()).isEqualTo("[1,7]");
	}

	@Test
	void taggingIsIdempotentWhenDocumentAlreadyHasTag() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.on("GET", "/api/tags/", request -> StubPaperlessServer.Response.json(TAG_PAGE_WITH_EXISTING));
		this.server.onJson("GET", "/api/documents/5/", DOCUMENT_5_TAGS_1_7);
		AtomicReference<String> patchMethod = new AtomicReference<>();
		this.server.on("PATCH", "/api/documents/5/", request -> {
			patchMethod.set(request.method());
			return StubPaperlessServer.Response.json(DOCUMENT_5_TAGS_1_7);
		});
		UploadTools tools = tools();

		TagDocumentResult result = tools.tagDocument(5, null, List.of(7), false);

		assertThat(result.addedTagIds()).isEmpty();
		assertThat(patchMethod.get()).isNull();
		assertThat(result.message()).contains("already has all requested tags");
	}

	@Test
	void tagsDocumentByCreatingMissingTag() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.on("GET", "/api/tags/", request -> StubPaperlessServer.Response.json(NO_TAGS));
		this.server.onJson("POST", "/api/tags/", 201, """
				{"id": 8, "name": "BrandNew", "slug": "brandnew", "document_count": 0, "children": []}
				""");
		this.server.onJson("GET", "/api/documents/5/", DOCUMENT_5_TAGS_1);
		this.server.onJson("PATCH", "/api/documents/5/", """
				{"id": 5, "title": "Doc", "content": "x", "tags": [1, 8], "notes": [], "custom_fields": []}
				""");
		UploadTools tools = tools();

		TagDocumentResult result = tools.tagDocument(5, List.of("BrandNew"), null, true);

		assertThat(result.addedTagIds()).containsExactly(8);
		assertThat(result.createdTags()).hasSize(1);
		assertThat(result.createdTags().get(0).name()).isEqualTo("BrandNew");
		assertThat(result.document().tagIds()).containsExactly(1, 8);
	}

	private UploadTools tools() {
		var client = this.server.client();
		PaperlessProperties properties = new PaperlessProperties(this.server.url(),
				"https://paperless.example.com", "test-token", null, null);
		return new UploadTools(client, new TagResolver(client), properties);
	}

	private static int countOccurrences(String text, String needle) {
		int count = 0;
		int index = 0;
		while ((index = text.indexOf(needle, index)) >= 0) {
			count++;
			index += needle.length();
		}
		return count;
	}

}
