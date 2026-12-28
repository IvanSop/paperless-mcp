package stream.happyhobo.paperlessmcp.client;

/**
 * Raw bytes returned by a Paperless binary endpoint (download, preview, thumbnail).
 */
public record BinaryResponse(byte[] data, String contentType, String filename) {

}
