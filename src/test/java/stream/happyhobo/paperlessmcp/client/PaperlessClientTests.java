package stream.happyhobo.paperlessmcp.client;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import stream.happyhobo.paperlessmcp.StubPaperlessServer;
import stream.happyhobo.paperlessmcp.api.ApiTagPage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaperlessClientTests {

	private StubPaperlessServer server;

	@AfterEach
	void stopServer() {
		if (this.server != null) {
			this.server.close();
		}
	}

	@Test
	void sendsTokenHeaderAndJoinsListQueryValues() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/tags/", "{\"count\":1,\"next\":null,\"previous\":null,\"results\":[]}");
		PaperlessClient client = this.server.client();

		ApiTagPage page = client.get("/api/tags/",
				Map.of("tags__id__all", List.of(1, 2), "page", 1), ApiTagPage.class);

		assertThat(page.count()).isEqualTo(1);
		StubPaperlessServer.Request request = this.server.lastRequest.get();
		assertThat(request.header("Authorization")).isEqualTo("Token test-token");
		String decoded = URLDecoder.decode(request.rawQuery(), StandardCharsets.UTF_8);
		assertThat(decoded).contains("tags__id__all=1,2").contains("page=1");
	}

	@Test
	void mapsErrorDetailToException() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.onJson("GET", "/api/tags/", 401,
				"{\"detail\":\"Authentication credentials were not provided.\"}");
		PaperlessClient client = this.server.client();

		assertThatThrownBy(() -> client.get("/api/tags/", Map.of(), ApiTagPage.class))
			.isInstanceOf(PaperlessException.class)
			.hasMessage("Paperless returned HTTP 401: Authentication credentials were not provided.")
			.satisfies(ex -> assertThat(((PaperlessException) ex).getStatusCode()).isEqualTo(401));
	}

	@Test
	void readsBinaryBodyAndContentType() throws Exception {
		this.server = new StubPaperlessServer();
		this.server.on("GET", "/api/documents/1/thumb/",
				request -> StubPaperlessServer.Response.bytes(200, "image/webp", new byte[] { 1, 2, 3 }));
		PaperlessClient client = this.server.client();

		BinaryResponse response = client.getBinary("/api/documents/1/thumb/", Map.of());

		assertThat(response.data()).containsExactly(1, 2, 3);
		assertThat(response.contentType()).isEqualTo("image/webp");
	}

}
