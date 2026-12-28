package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiStoragePath;

public record StoragePathSummary(Integer id, String name, String path, String slug, Integer documentCount) {

	public static StoragePathSummary from(ApiStoragePath path) {
		return new StoragePathSummary(path.id(), path.name(), path.path(), path.slug(), path.documentCount());
	}

}
