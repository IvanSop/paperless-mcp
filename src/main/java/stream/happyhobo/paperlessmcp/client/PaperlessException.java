package stream.happyhobo.paperlessmcp.client;

/**
 * Raised when a Paperless-ngx request fails. The message is safe to show to an MCP client:
 * it never contains the configured API token.
 */
public class PaperlessException extends RuntimeException {

	private final int statusCode;

	public PaperlessException(int statusCode, String message, Throwable cause) {
		super(message, cause);
		this.statusCode = statusCode;
	}

	/**
	 * HTTP status returned by Paperless, or {@code 0} when the instance was unreachable.
	 */
	public int getStatusCode() {
		return statusCode;
	}

}
