package stream.happyhobo.paperlessmcp.tools;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import stream.happyhobo.paperlessmcp.StubPaperlessServer;
import stream.happyhobo.paperlessmcp.model.PagedResult;
import stream.happyhobo.paperlessmcp.model.TagSummary;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class TaxonomyToolsTests {

	private StubPaperlessServer server;

	@AfterEach
	void stopServer() {
		if (this.server != null) {
			this.server.close();
		}
	}

	@Test
	void listsTagsWithPagination() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/tags/", """
				{"count": 10, "next": "http://paperless/api/tags/?page=3&page_size=2", "previous": "http://paperless/api/tags/?page=1&page_size=2",
				 "results": [
				   {"id": 1, "name": "tax", "slug": "tax", "color": "#ff0000", "text_color": "#ffffff",
				    "document_count": 5, "is_inbox_tag": false, "parent": null,
				    "children": [2, {"id": 3, "name": "tax-child", "children": []}],
				    "matching_algorithm": 0, "match": ""},
				   {"id": 2, "name": "tax-2024", "slug": "tax-2024", "document_count": 1, "is_inbox_tag": false, "children": []}
				 ]}
				""");
		TaxonomyTools tools = new TaxonomyTools(this.server.client());

		PagedResult<TagSummary> result = tools.listTags("tax", "name", 2, 2);

		assertThat(result.results()).hasSize(2);
		assertThat(result.results().get(0).name()).isEqualTo("tax");
		assertThat(result.results().get(0).childIds()).containsExactly(2, 3);
		assertThat(result.pagination().page()).isEqualTo(2);
		assertThat(result.pagination().hasNext()).isTrue();
		assertThat(result.pagination().hasPrevious()).isTrue();
		assertThat(result.pagination().nextPage()).isEqualTo(3);
		assertThat(result.pagination().previousPage()).isEqualTo(1);
		assertThat(result.pagination().message()).contains("Page 2 of 5").contains("request page 3");
		String decoded = URLDecoder.decode(this.server.lastRequest.get().rawQuery(), StandardCharsets.UTF_8);
		assertThat(decoded).contains("name__icontains=tax").contains("ordering=name")
			.contains("page=2")
			.contains("page_size=2");
	}

	@Test
	void createsTagWithSnakeCaseFields() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("POST", "/api/tags/", 201, """
				{"id": 8, "name": "new-tag", "slug": "new-tag", "color": "#00ff00", "parent": 1,
				 "is_inbox_tag": false, "document_count": 0, "children": []}
				""");
		TaxonomyTools tools = new TaxonomyTools(this.server.client());

		TagSummary tag = tools.createTag("new-tag", "#00ff00", 1, false, "abc", 3);

		assertThat(tag.id()).isEqualTo(8);
		assertThat(tag.name()).isEqualTo("new-tag");
		assertThat(tag.parentId()).isEqualTo(1);
		var body = JsonMapper.builder().build().readTree(this.server.lastRequest.get().bodyText());
		assertThat(body.get("name").asString()).isEqualTo("new-tag");
		assertThat(body.get("color").asString()).isEqualTo("#00ff00");
		assertThat(body.get("parent").asInt()).isEqualTo(1);
		assertThat(body.get("is_inbox_tag").asBoolean()).isFalse();
		assertThat(body.get("match").asString()).isEqualTo("abc");
		assertThat(body.get("matching_algorithm").asInt()).isEqualTo(3);
	}

}
