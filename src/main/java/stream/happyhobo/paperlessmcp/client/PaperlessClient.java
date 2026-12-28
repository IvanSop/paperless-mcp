package stream.happyhobo.paperlessmcp.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import stream.happyhobo.paperlessmcp.api.ApiError;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Thin HTTP client for the Paperless-ngx API.
 *
 * <p>Tool classes use this instead of talking to {@link RestClient} directly, so auth,
 * timeouts, JSON deserialization and error messages stay in one place.
 */
@Component
public class PaperlessClient {

	private static final int MAX_ERROR_BODY_CHARS = 500;

	private static final Logger log = LoggerFactory.getLogger(PaperlessClient.class);

	private final RestClient restClient;

	private final ObjectMapper objectMapper;

	private final String baseUrl;

	public PaperlessClient(PaperlessProperties properties, ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
		this.baseUrl = properties.url();

		HttpClient httpClient = HttpClient.newBuilder()
			.connectTimeout(properties.connectTimeout())
			.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(properties.readTimeout());

		this.restClient = RestClient.builder()
			.baseUrl(this.baseUrl)
			.defaultHeader(HttpHeaders.AUTHORIZATION, "Token " + properties.token())
			.defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
			.requestFactory(requestFactory)
			.build();
	}

	public <T> T get(String path, Map<String, ?> query, Class<T> responseType, Object... uriVariables) {
		return exchange(HttpMethod.GET, path, query, null, responseType, uriVariables);
	}

	public <T> T post(String path, Map<String, ?> query, Object body, Class<T> responseType,
			Object... uriVariables) {
		return exchange(HttpMethod.POST, path, query, body, responseType, uriVariables);
	}

	public <T> T patch(String path, Map<String, ?> query, Object body, Class<T> responseType,
			Object... uriVariables) {
		return exchange(HttpMethod.PATCH, path, query, body, responseType, uriVariables);
	}

	/**
	 * Send a multipart request, used for document uploads. Text parts go in
	 * {@code parts} as strings or lists of strings; file parts as
	 * {@link org.springframework.core.io.Resource}.
	 */
	public <T> T postMultipart(String path, Map<String, ?> query, MultiValueMap<String, Object> parts,
			Class<T> responseType, Object... uriVariables) {
		return execute("POST", path, () -> {
			RestClient.RequestBodySpec request = this.restClient.method(HttpMethod.POST)
				.uri(uriBuilder -> buildUri(uriBuilder, path, query, uriVariables));
			request.contentType(MediaType.MULTIPART_FORM_DATA).body(parts);
			return request.retrieve().body(responseType);
		});
	}

	public BinaryResponse getBinary(String path, Map<String, ?> query, Object... uriVariables) {
		return execute("GET", path, () -> {
			ResponseEntity<byte[]> entity = this.restClient.method(HttpMethod.GET)
				.uri(uriBuilder -> buildUri(uriBuilder, path, query, uriVariables))
				.retrieve()
				.toEntity(byte[].class);
			MediaType contentType = entity.getHeaders().getContentType();
			return new BinaryResponse(
					(entity.getBody() == null) ? new byte[0] : entity.getBody(),
					(contentType == null) ? MediaType.APPLICATION_OCTET_STREAM_VALUE : contentType.toString(),
					filename(entity.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)));
		});
	}

	private <T> T exchange(HttpMethod method, String path, Map<String, ?> query, Object body,
			Class<T> responseType, Object... uriVariables) {
		return execute(method.name(), path, () -> {
			RestClient.RequestBodySpec request = this.restClient.method(method)
				.uri(uriBuilder -> buildUri(uriBuilder, path, query, uriVariables));
			if (body != null) {
				request.contentType(MediaType.APPLICATION_JSON).body(body);
			}
			return request.retrieve().body(responseType);
		});
	}

	private <T> T execute(String method, String path, Supplier<T> request) {
		long start = System.nanoTime();
		try {
			T result = request.get();
			log.info("Paperless API {} {} -> OK ({} ms)", method, path, elapsedMillis(start));
			return result;
		}
		catch (RestClientResponseException ex) {
			int status = ex.getStatusCode().value();
			log.warn("Paperless API {} {} -> HTTP {} ({} ms)", method, path, status, elapsedMillis(start));
			throw new PaperlessException(status,
					"Paperless returned HTTP " + status + ": " + summarize(ex.getResponseBodyAsString()), ex);
		}
		catch (ResourceAccessException ex) {
			log.warn("Paperless API {} {} -> unreachable ({} ms): {}", method, path, elapsedMillis(start),
					ex.getMessage());
			throw new PaperlessException(0,
					"Cannot reach Paperless at " + this.baseUrl + ": " + ex.getMessage(), ex);
		}
		catch (RestClientException ex) {
			log.warn("Paperless API {} {} -> invalid response ({} ms): {}", method, path, elapsedMillis(start),
					ex.getMessage());
			throw new PaperlessException(0,
					"Invalid response from Paperless: " + ex.getMessage(), ex);
		}
	}

	private long elapsedMillis(long startNanos) {
		return (System.nanoTime() - startNanos) / 1_000_000;
	}

	private URI buildUri(UriBuilder uriBuilder, String path, Map<String, ?> query, Object... uriVariables) {
		uriBuilder.path(path);
		if (query != null) {
			query.forEach((name, value) -> {
				if (value == null) {
					return;
				}
				String text;
				if (value instanceof Iterable<?> iterable) {
					text = java.util.stream.StreamSupport.stream(iterable.spliterator(), false)
						.map(String::valueOf)
						.collect(Collectors.joining(","));
				}
				else if (value instanceof Object[] array) {
					text = Arrays.stream(array).map(String::valueOf).collect(Collectors.joining(","));
				}
				else {
					text = value.toString();
				}
				if (!text.isEmpty()) {
					uriBuilder.queryParam(name, text);
				}
			});
		}
		return uriBuilder.build(uriVariables);
	}

	private String filename(String contentDisposition) {
		if (contentDisposition == null || contentDisposition.isBlank()) {
			return null;
		}
		try {
			return ContentDisposition.parse(contentDisposition).getFilename();
		}
		catch (IllegalArgumentException ex) {
			return null;
		}
	}

	private String summarize(String body) {
		if (body == null || body.isBlank()) {
			return "(empty response body)";
		}
		try {
			ApiError error = this.objectMapper.readValue(body, ApiError.class);
			String message = error.bestMessage();
			if (message != null) {
				return truncate(message.strip());
			}
		}
		catch (JacksonException ignored) {
			// Not a modeled error body: fall back to the raw text below.
		}
		return truncate(body.strip());
	}

	private String truncate(String text) {
		return (text.length() <= MAX_ERROR_BODY_CHARS) ? text
				: text.substring(0, MAX_ERROR_BODY_CHARS) + "...";
	}

}
