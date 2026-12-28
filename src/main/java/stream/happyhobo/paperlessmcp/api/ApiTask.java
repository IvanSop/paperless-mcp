package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiTask(
		Long id,
		@JsonProperty("task_id") String taskId,
		@JsonProperty("task_type") String taskType,
		@JsonProperty("task_type_display") String taskTypeDisplay,
		@JsonProperty("trigger_source") String triggerSource,
		@JsonProperty("trigger_source_display") String triggerSourceDisplay,
		String status,
		@JsonProperty("status_display") String statusDisplay,
		@JsonProperty("date_created") String dateCreated,
		@JsonProperty("date_started") String dateStarted,
		@JsonProperty("date_done") String dateDone,
		@JsonProperty("duration_seconds") Double durationSeconds,
		@JsonProperty("wait_time_seconds") Double waitTimeSeconds,
		@JsonProperty("input_data") Object inputData,
		@JsonProperty("result_data") Object resultData,
		@JsonProperty("related_document_ids") List<Integer> relatedDocumentIds,
		Boolean acknowledged,
		Integer owner) {

}
