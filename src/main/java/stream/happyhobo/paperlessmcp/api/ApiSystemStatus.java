package stream.happyhobo.paperlessmcp.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiSystemStatus(
		@JsonProperty("pngx_version") String pngxVersion,
		@JsonProperty("server_os") String serverOs,
		@JsonProperty("install_type") String installType,
		ApiStorage storage,
		ApiDatabase database,
		ApiTasks tasks,
		ApiIndex index,
		ApiClassifier classifier,
		@JsonProperty("sanity_check") ApiSanityCheck sanityCheck) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiStorage(Long total, Long available) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiDatabase(String type, String url, String status, String error,
			@JsonProperty("migration_status") ApiMigrationStatus migrationStatus) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiMigrationStatus(@JsonProperty("latest_migration") String latestMigration,
			@JsonProperty("unapplied_migrations") java.util.List<String> unappliedMigrations) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiTasks(
			@JsonProperty("redis_url") String redisUrl,
			@JsonProperty("redis_status") String redisStatus,
			@JsonProperty("redis_error") String redisError,
			@JsonProperty("celery_status") String celeryStatus,
			ApiTaskSummary summary) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiTaskSummary(Integer days, @JsonProperty("total_count") Integer totalCount,
			@JsonProperty("pending_count") Integer pendingCount,
			@JsonProperty("success_count") Integer successCount,
			@JsonProperty("failure_count") Integer failureCount) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiIndex(String status, String error, @JsonProperty("last_modified") String lastModified) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiClassifier(String status, String error, @JsonProperty("last_trained") String lastTrained) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ApiSanityCheck(String status, String error, @JsonProperty("last_run") String lastRun) {
	}

}
