package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiMetadataEntry;

public record MetadataEntry(String namespace, String prefix, String key, String value) {

	public static MetadataEntry from(ApiMetadataEntry entry) {
		return new MetadataEntry(entry.namespace(), entry.prefix(), entry.key(), entry.value());
	}

}
