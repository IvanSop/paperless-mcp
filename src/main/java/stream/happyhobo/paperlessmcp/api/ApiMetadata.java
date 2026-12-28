package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiMetadata(
		@JsonProperty("original_checksum") String originalChecksum,
		@JsonProperty("original_size") Long originalSize,
		@JsonProperty("original_mime_type") String originalMimeType,
		@JsonProperty("media_filename") String mediaFilename,
		@JsonProperty("has_archive_version") Boolean hasArchiveVersion,
		@JsonProperty("original_metadata") List<ApiMetadataEntry> originalMetadata,
		@JsonProperty("archive_checksum") String archiveChecksum,
		@JsonProperty("archive_media_filename") String archiveMediaFilename,
		@JsonProperty("original_filename") String originalFilename,
		@JsonProperty("archive_size") Long archiveSize,
		@JsonProperty("archive_metadata") List<ApiMetadataEntry> archiveMetadata,
		String lang,
		List<ApiBarcode> barcodes) {

}
