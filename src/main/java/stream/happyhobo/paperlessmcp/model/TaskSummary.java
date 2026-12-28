package stream.happyhobo.paperlessmcp.model;

import java.util.List;

import stream.happyhobo.paperlessmcp.api.ApiTask;

public record TaskSummary(
		Long id,
		String taskId,
		String taskType,
		String triggerSource,
		String status,
		String dateCreated,
		String dateStarted,
		String dateDone,
		Double durationSeconds,
		Double waitTimeSeconds,
		List<Integer> relatedDocumentIds,
		Boolean acknowledged,
		Object resultData) {

	public static TaskSummary from(ApiTask task) {
		return new TaskSummary(
				task.id(),
				task.taskId(),
				task.taskType(),
				task.triggerSource(),
				task.status(),
				task.dateCreated(),
				task.dateStarted(),
				task.dateDone(),
				task.durationSeconds(),
				task.waitTimeSeconds(),
				(task.relatedDocumentIds() == null) ? List.of() : task.relatedDocumentIds(),
				task.acknowledged(),
				task.resultData());
	}

}
