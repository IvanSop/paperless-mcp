package stream.happyhobo.paperlessmcp.model;

/**
 * Builds browser-facing Paperless URLs from the configured public base URL.
 */
public final class PublicUrls {

	private PublicUrls() {
	}

	public static String document(String publicUrl, Long id) {
		if (publicUrl == null || id == null) {
			return null;
		}
		return publicUrl + "/documents/" + id + "/details";
	}

}
