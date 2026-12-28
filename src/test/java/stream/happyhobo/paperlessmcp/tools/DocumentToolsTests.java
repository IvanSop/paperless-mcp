package stream.happyhobo.paperlessmcp.tools;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import io.modelcontextprotocol.spec.McpSchema.BlobResourceContents;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.EmbeddedResource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import stream.happyhobo.paperlessmcp.StubPaperlessServer;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.DocumentDetail;
import stream.happyhobo.paperlessmcp.model.DocumentMetadata;
import stream.happyhobo.paperlessmcp.model.DocumentNote;
import stream.happyhobo.paperlessmcp.model.DocumentSummary;
import stream.happyhobo.paperlessmcp.model.PagedResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentToolsTests {

	private static final String DOCUMENT_PAGE = """
			{
			  "count": 3,
			  "next": "http://paperless/api/documents/?page=2&page_size=2",
			  "previous": null,
			  "results": [
			    {
			      "id": 101, "title": "Invoice", "content": "OCR text of invoice",
			      "correspondent": 4, "document_type": 5, "storage_path": 6,
			      "tags": [1, 2], "created": "2024-01-02", "added": "2024-01-03T10:00:00Z",
			      "modified": "2024-01-04T10:00:00Z", "archive_serial_number": 7,
			      "original_file_name": "invoice.pdf", "archived_file_name": "0000101.pdf",
			      "page_count": 2, "mime_type": "application/pdf", "owner": 1,
			      "user_can_change": true, "notes": [
			        {"id": 1, "note": "note text", "format": "plain", "created": "2024-01-05T10:00:00Z",
			         "user": {"id": 1, "username": "alice"}}
			      ],
			      "custom_fields": [{"field": 9, "value": "abc"}],
			      "duplicate_documents": [{"id": 55, "title": "Copy", "deleted_at": null}],
			      "__search_hit__": {"score": 0.5, "highlights": "<span class=\\"match\\">Invoice</span>", "rank": 0},
			      "ignored_extra": true
			    },
			    {"id": 102, "title": "Second", "content": "x", "tags": []}
			  ]
			}
			""";

	private static final String DOCUMENT = """
			{
			  "id": 101, "title": "Invoice", "content": "OCR text of invoice",
			  "correspondent": 4, "document_type": 5, "storage_path": 6,
			  "tags": [1, 2], "created": "2024-01-02", "added": "2024-01-03T10:00:00Z",
			  "modified": "2024-01-04T10:00:00Z", "archive_serial_number": 7,
			  "original_file_name": "invoice.pdf", "archived_file_name": "0000101.pdf",
			  "page_count": 2, "mime_type": "application/pdf", "owner": 1,
			  "user_can_change": true,
			  "notes": [
			    {"id": 1, "note": "note text", "format": "plain", "created": "2024-01-05T10:00:00Z",
			     "user": {"id": 1, "username": "alice"}}
			  ],
			  "custom_fields": [{"field": 9, "value": "abc"}],
			  "duplicate_documents": [{"id": 55, "title": "Copy", "deleted_at": null}]
			}
			""";

	private StubPaperlessServer server;

	@AfterEach
	void stopServer() {
		if (this.server != null) {
			this.server.close();
		}
	}

	@Test
	void listsDocumentsWithAllFiltersAndPagination() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/documents/", DOCUMENT_PAGE);
		DocumentTools tools = tools();

		PagedResult<DocumentSummary> result = tools.listDocuments("invoice", "inv", "title:invoice",
				List.of(1, 2), List.of(3), "tax", 4, "acme", 5, "bill", 6, 7L, "2024-01-01", "2024-01-31",
				"2024-02-01", "2024-02-28", true, false, true, "-created", 1, 2);

		assertThat(result.results()).hasSize(2);
		DocumentSummary first = result.results().get(0);
		assertThat(first.id()).isEqualTo(101);
		assertThat(first.url()).isEqualTo("https://paperless.example.com/documents/101/details");
		assertThat(first.title()).isEqualTo("Invoice");
		assertThat(first.tagIds()).containsExactly(1, 2);
		assertThat(first.searchHit().highlights()).contains("Invoice");
		assertThat(first.searchHit().rank()).isZero();
		assertThat(result.pagination().count()).isEqualTo(3);
		assertThat(result.pagination().page()).isEqualTo(1);
		assertThat(result.pagination().totalPages()).isEqualTo(2);
		assertThat(result.pagination().hasNext()).isTrue();
		assertThat(result.pagination().nextPage()).isEqualTo(2);
		assertThat(result.pagination().message()).contains("More results are available: request page 2.");

		String decoded = URLDecoder.decode(this.server.lastRequest.get().rawQuery(), StandardCharsets.UTF_8);
		assertThat(decoded).contains("text=invoice")
			.contains("title_search=inv")
			.contains("query=title:invoice")
			.contains("tags__id__all=1,2")
			.contains("tags__id__in=3")
			.contains("tags__name__icontains=tax")
			.contains("correspondent__id=4")
			.contains("correspondent__name__icontains=acme")
			.contains("document_type__id=5")
			.contains("document_type__name__icontains=bill")
			.contains("storage_path__id=6")
			.contains("archive_serial_number=7")
			.contains("created__date__gte=2024-01-01")
			.contains("created__date__lte=2024-01-31")
			.contains("added__date__gte=2024-02-01")
			.contains("added__date__lte=2024-02-28")
			.contains("is_in_inbox=true")
			.contains("is_tagged=false")
			.contains("has_duplicates=true")
			.contains("ordering=-created")
			.contains("page=1")
			.contains("page_size=2");
	}

	@Test
	void validatesPageAndPageSize() throws Exception {
		this.server = new StubPaperlessServer();
		DocumentTools tools = tools();

		assertThatThrownBy(() -> tools.listDocuments(null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, null, null, null, null, 0, 25))
			.hasMessage("page must be at least 1");
		assertThatThrownBy(() -> tools.listDocuments(null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, null, null, null, null, 1, 101))
			.hasMessage("pageSize must be between 1 and 100");
		assertThatThrownBy(() -> tools.listDocuments(null, null, null, null, null, null, null, null, null,
				null, null, null, "2024-13-40", null, null, null, null, null, null, null, 1, 25))
			.hasMessage("createdFrom must be an ISO date (YYYY-MM-DD)");
	}

	@Test
	void getsDocumentDetailMetadataAndNotes() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/documents/101/", DOCUMENT);
		this.server.onJson("GET", "/api/documents/101/metadata/", """
				{
				  "original_checksum": "abc", "original_size": 123, "original_mime_type": "application/pdf",
				  "media_filename": "0000101.pdf", "has_archive_version": true,
				  "original_metadata": [{"namespace": "http://ns", "prefix": "pdf", "key": "Author", "value": "Alice"}],
				  "archive_checksum": "def", "archive_media_filename": "0000101a.pdf",
				  "original_filename": "invoice.pdf", "archive_size": 100,
				  "archive_metadata": [], "lang": "en", "barcodes": [{"page": 1, "value": "123", "format": "code128"}]
				}
				""");
		this.server.onJson("GET", "/api/documents/101/notes/", """
				[{"id": 2, "note": "hello", "format": "markdown", "created": "2024-01-05T10:00:00Z",
				  "user": {"id": 1, "username": "bob"}}]
				""");
		DocumentTools tools = tools();

		DocumentDetail detail = tools.getDocument(101);
		assertThat(detail.url()).isEqualTo("https://paperless.example.com/documents/101/details");
		assertThat(detail.content()).isEqualTo("OCR text of invoice");
		assertThat(detail.tagIds()).containsExactly(1, 2);
		assertThat(detail.notes()).hasSize(1);
		assertThat(detail.notes().get(0).username()).isEqualTo("alice");
		assertThat(detail.customFields()).hasSize(1);
		assertThat(detail.customFields().get(0).fieldId()).isEqualTo(9);
		assertThat(detail.duplicateDocuments()).hasSize(1);

		DocumentMetadata metadata = tools.getDocumentMetadata(101);
		assertThat(metadata.originalFilename()).isEqualTo("invoice.pdf");
		assertThat(metadata.hasArchiveVersion()).isTrue();
		assertThat(metadata.originalMetadata()).hasSize(1);
		assertThat(metadata.barcodes()).hasSize(1);
		assertThat(metadata.barcodes().get(0).format()).isEqualTo("code128");

		List<DocumentNote> notes = tools.listDocumentNotes(101);
		assertThat(notes).hasSize(1);
		assertThat(notes.get(0).note()).isEqualTo("hello");
	}

	@Test
	void returnsBinaryEndpointsAsEmbeddedResources() throws Exception {
		this.server = new StubPaperlessServer();
		byte[] pdf = "fake-pdf".getBytes(StandardCharsets.UTF_8);
		this.server.on("GET", "/api/documents/101/download/",
				request -> StubPaperlessServer.Response.bytes(200, "application/pdf", pdf));
		this.server.on("GET", "/api/documents/101/preview/",
				request -> StubPaperlessServer.Response.bytes(200, "image/png", new byte[] { 9, 8 }));
		this.server.on("GET", "/api/documents/101/thumb/",
				request -> StubPaperlessServer.Response.bytes(200, "image/webp", new byte[] { 7 }));
		DocumentTools tools = tools();

		CallToolResult download = tools.downloadDocument(101, true);
		assertThat(this.server.lastRequest.get().rawQuery()).contains("original=true");
		assertEmbedded(download, "paperless://documents/101/download?original=true", "application/pdf", pdf);

		CallToolResult preview = tools.getDocumentPreview(101);
		assertEmbedded(preview, "paperless://documents/101/preview", "image/png", new byte[] { 9, 8 });

		CallToolResult thumb = tools.getDocumentThumbnail(101);
		assertEmbedded(thumb, "paperless://documents/101/thumb", "image/webp", new byte[] { 7 });
	}

	private static void assertEmbedded(CallToolResult result, String uri, String mimeType, byte[] data) {
		assertThat(result.content()).hasSize(2);
		assertThat(result.content().get(1)).isInstanceOf(EmbeddedResource.class);
		EmbeddedResource resource = (EmbeddedResource) result.content().get(1);
		BlobResourceContents blob = (BlobResourceContents) resource.resource();
		assertThat(blob.uri()).isEqualTo(uri);
		assertThat(blob.mimeType()).isEqualTo(mimeType);
		assertThat(Base64.getDecoder().decode(blob.blob())).isEqualTo(data);
	}

	private DocumentTools tools() {
		PaperlessProperties properties = new PaperlessProperties(this.server.url(),
				"https://paperless.example.com", "test-token", null, null);
		return new DocumentTools(this.server.client(), properties);
	}

}
