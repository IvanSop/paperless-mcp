package stream.happyhobo.paperlessmcp.tools;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import stream.happyhobo.paperlessmcp.StubPaperlessServer;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.DocumentSummary;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpdateToolsTests {

	private StubPaperlessServer server;

	@AfterEach
	void stopServer() {
		if (this.server != null) {
			this.server.close();
		}
	}

	@Test
	void updatesCreatedDateAndTitleViaPatch() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("PATCH", "/api/documents/5/", """
				{"id": 5, "title": "Corrected title", "created": "2024-05-01",
				 "tags": [1], "notes": [], "custom_fields": []}
				""");
		UpdateTools tools = tools();

		DocumentSummary updated = tools.updateDocument(5, "Corrected title", "2024-05-01", null, null, null,
				null, null, null, null, null);

		assertThat(updated.id()).isEqualTo(5);
		assertThat(updated.title()).isEqualTo("Corrected title");
		assertThat(updated.created()).isEqualTo("2024-05-01");
		assertThat(updated.url()).isEqualTo("https://paperless.example.com/documents/5/details");
		StubPaperlessServer.Request request = this.server.lastRequest.get();
		assertThat(request.method()).isEqualTo("PATCH");
		JsonNode body = JsonMapper.builder().build().readTree(request.bodyText());
		assertThat(body.get("title").asString()).isEqualTo("Corrected title");
		assertThat(body.get("created").asString()).isEqualTo("2024-05-01");
		assertThat(body.has("tags")).isFalse();
	}

	@Test
	void updatesAndClearsNullableMetadata() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("PATCH", "/api/documents/5/", """
				{"id": 5, "title": "Doc", "created": "2024-01-01", "correspondent": null,
				 "document_type": 3, "storage_path": 4, "archive_serial_number": null,
				 "tags": [], "notes": [], "custom_fields": []}
				""");
		UpdateTools tools = tools();

		DocumentSummary updated = tools.updateDocument(5, null, null, null, 3, 4, null,
				true, false, false, true);

		assertThat(updated.correspondentId()).isNull();
		assertThat(updated.documentTypeId()).isEqualTo(3);
		assertThat(updated.storagePathId()).isEqualTo(4);
		assertThat(updated.archiveSerialNumber()).isNull();
		JsonNode body = JsonMapper.builder().build().readTree(this.server.lastRequest.get().bodyText());
		assertThat(body.has("correspondent")).isTrue();
		assertThat(body.get("correspondent").isNull()).isTrue();
		assertThat(body.get("document_type").asInt()).isEqualTo(3);
		assertThat(body.get("storage_path").asInt()).isEqualTo(4);
		assertThat(body.has("archive_serial_number")).isTrue();
		assertThat(body.get("archive_serial_number").isNull()).isTrue();
		assertThat(body.has("title")).isFalse();
		assertThat(body.has("created")).isFalse();
	}

	@Test
	void validatesUpdateInputs() throws Exception {
		this.server = new StubPaperlessServer();
		UpdateTools tools = tools();

		assertThatThrownBy(() -> tools.updateDocument(5, null, null, null, null, null, null, null, null, null,
				null))
			.hasMessage("Provide at least one field to update");
		assertThatThrownBy(() -> tools.updateDocument(5, null, "2024-13-40", null, null, null, null, null,
				null, null, null))
			.hasMessage("created must be an ISO date (YYYY-MM-DD)");
		assertThatThrownBy(() -> tools.updateDocument(5, null, null, 2, null, null, null, true, null, null,
				null))
			.hasMessage("Pass either correspondentId or clearCorrespondent, not both");
		assertThatThrownBy(() -> tools.updateDocument(0, null, "2024-05-01", null, null, null, null, null,
				null, null, null))
			.hasMessage("documentId must be a positive integer");
		assertThatThrownBy(() -> tools.updateDocument(5, "x".repeat(129), null, null, null, null, null, null,
				null, null, null))
			.hasMessage("title must be at most 128 characters");
	}

	private UpdateTools tools() {
		PaperlessProperties properties = new PaperlessProperties(this.server.url(),
				"https://paperless.example.com", "test-token", null, null);
		return new UpdateTools(this.server.client(), properties);
	}

}
