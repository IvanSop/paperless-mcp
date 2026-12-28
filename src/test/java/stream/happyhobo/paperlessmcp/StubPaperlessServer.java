package stream.happyhobo.paperlessmcp;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import tools.jackson.databind.json.JsonMapper;

/**
 * Minimal in-process HTTP server for client/tool tests.
 */
public final class StubPaperlessServer implements AutoCloseable {

	@FunctionalInterface
	public interface Handler {

		Response handle(Request request) throws IOException;

	}

	public record Request(String method, String path, String rawQuery, byte[] body,
			Map<String, java.util.List<String>> headers) {

		public String bodyText() {
			return new String(this.body, StandardCharsets.UTF_8);
		}

		public String header(String name) {
			for (Map.Entry<String, java.util.List<String>> entry : this.headers.entrySet()) {
				if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
					return entry.getValue().get(0);
				}
			}
			return null;
		}

	}

	public record Response(int status, String contentType, byte[] body) {

		public static Response json(int status, String body) {
			return new Response(status, "application/json", body.getBytes(StandardCharsets.UTF_8));
		}

		public static Response json(String body) {
			return json(200, body);
		}

		public static Response bytes(int status, String contentType, byte[] body) {
			return new Response(status, contentType, body);
		}

	}

	private final HttpServer server;

	private final Map<String, Handler> handlers = new ConcurrentHashMap<>();

	public final AtomicReference<Request> lastRequest = new AtomicReference<>();

	public StubPaperlessServer() throws IOException {
		this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		this.server.createContext("/", this::dispatch);
		this.server.start();
	}

	public StubPaperlessServer on(String method, String path, Handler handler) {
		this.handlers.put(method + " " + path, handler);
		return this;
	}

	public StubPaperlessServer onJson(String method, String path, int status, String body) {
		return on(method, path, request -> Response.json(status, body));
	}

	public StubPaperlessServer onJson(String method, String path, String body) {
		return onJson(method, path, 200, body);
	}

	private void dispatch(HttpExchange exchange) throws IOException {
		byte[] requestBody = exchange.getRequestBody().readAllBytes();
		String path = exchange.getRequestURI().getPath();
		Request request = new Request(exchange.getRequestMethod(), path, exchange.getRequestURI().getRawQuery(),
				requestBody, Map.copyOf(exchange.getRequestHeaders()));
		this.lastRequest.set(request);
		Handler handler = this.handlers.get(exchange.getRequestMethod() + " " + path);
		Response response = (handler == null)
				? Response.json(404, "{\"detail\":\"No stub for " + exchange.getRequestMethod() + " " + path + "\"}")
				: handler.handle(request);
		exchange.getResponseHeaders().add("Content-Type", response.contentType());
		exchange.sendResponseHeaders(response.status(), response.body().length);
		try (OutputStream out = exchange.getResponseBody()) {
			out.write(response.body());
		}
	}

	public String url() {
		return "http://127.0.0.1:" + this.server.getAddress().getPort();
	}

	public PaperlessClient client() {
		PaperlessProperties properties = new PaperlessProperties(url(), null, "test-token",
				Duration.ofSeconds(2), Duration.ofSeconds(2));
		return new PaperlessClient(properties, JsonMapper.builder().build());
	}

	@Override
	public void close() {
		this.server.stop(0);
	}

}
