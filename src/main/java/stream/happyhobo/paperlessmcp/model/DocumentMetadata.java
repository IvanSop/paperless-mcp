package stream.happyhobo.paperlessmcp.model;

import java.util.List;

import stream.happyhobo.paperlessmcp.api.ApiMetadata;

public record DocumentMetadata(
		String originalChecksum,
		Long originalSize,
		String originalMimeType,
		String mediaFilename,
		Boolean hasArchiveVersion,
		List<MetadataEntry> originalMetadata,
		String archiveChecksum,
		String archiveMediaFilename,
		String originalFilename,
		Long archiveSize,
		List<MetadataEntry> archiveMetadata,
		String lang,
		List<DocumentBarcode> barcodes) {

	public static DocumentMetadata from(ApiMetadata metadata) {
		return new DocumentMetadata(
				metadata.originalChecksum(),
				metadata.originalSize(),
				metadata.originalMimeType(),
				metadata.mediaFilename(),
				metadata.hasArchiveVersion(),
				(metadata.originalMetadata() == null) ? List.of()
						: metadata.originalMetadata().stream().map(MetadataEntry::from).toList(),
				metadata.archiveChecksum(),
				metadata.archiveMediaFilename(),
				metadata.originalFilename(),
				metadata.archiveSize(),
				(metadata.archiveMetadata() == null) ? List.of()
						: metadata.archiveMetadata().stream().map(MetadataEntry::from).toList(),
				metadata.lang(),
				(metadata.barcodes() == null) ? List.of()
						: metadata.barcodes().stream().map(DocumentBarcode::from).toList());
	}

}
