package stream.happyhobo.paperlessmcp.model;

import java.util.List;

public record UploadResult(
		String taskId,
		String status,
		List<Integer> documentIds,
		DocumentSummary document,
		String message) {

}
