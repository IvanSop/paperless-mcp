package stream.happyhobo.paperlessmcp.config;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Connection settings for the Paperless-ngx instance this server talks to.
 *
 * <p>The API token is configured here (never supplied by the MCP client) and is sent as
 * {@code Authorization: Token <token>} on every request.
 */
@Validated
@ConfigurationProperties(prefix = "paperless")
public record PaperlessProperties(
		@NotBlank(message = "paperless.url is required (set PAPERLESS_URL)")
		@Pattern(regexp = "https?://.+", message = "paperless.url must start with http:// or https://")
		String url,

		@Pattern(regexp = "^$|https?://.+", message = "paperless.public-url must start with http:// or https://")
		String publicUrl,

		@NotBlank(message = "paperless.token is required (set PAPERLESS_TOKEN)")
		String token,

		@DefaultValue("5s") Duration connectTimeout,

		@DefaultValue("30s") Duration readTimeout) {

	public PaperlessProperties {
		url = normalizeBaseUrl(url);
		publicUrl = (publicUrl == null || publicUrl.isBlank())
				? url : normalizeBaseUrl(publicUrl);
	}

	private static String normalizeBaseUrl(String value) {
		if (value == null) {
			return null;
		}
		return value.trim().replaceAll("/+$", "");
	}

}
