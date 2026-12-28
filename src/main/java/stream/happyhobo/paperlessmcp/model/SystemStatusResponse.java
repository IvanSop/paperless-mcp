package stream.happyhobo.paperlessmcp.model;

import java.util.List;

import stream.happyhobo.paperlessmcp.api.ApiSystemStatus;

public record SystemStatusResponse(
		String url,
		String version,
		String serverOs,
		String installType,
		Storage storage,
		Database database,
		Tasks tasks,
		ComponentStatus index,
		ComponentStatus classifier,
		ComponentStatus sanityCheck) {

	public record Storage(Long total, Long available) {
	}

	public record Database(String type, String status, String error, String latestMigration,
			List<String> unappliedMigrations) {
	}

	public record Tasks(String redisStatus, String redisError, String celeryStatus, TaskSummaryInfo summary) {
	}

	public record TaskSummaryInfo(Integer days, Integer totalCount, Integer pendingCount, Integer successCount,
			Integer failureCount) {
	}

	public record ComponentStatus(String status, String error, String lastRun) {
	}

	public static SystemStatusResponse from(String url, ApiSystemStatus status) {
		ApiSystemStatus.ApiStorage storage = status.storage();
		ApiSystemStatus.ApiDatabase database = status.database();
		ApiSystemStatus.ApiTasks tasks = status.tasks();
		ApiSystemStatus.ApiIndex index = status.index();
		ApiSystemStatus.ApiClassifier classifier = status.classifier();
		ApiSystemStatus.ApiSanityCheck sanityCheck = status.sanityCheck();
		return new SystemStatusResponse(
				url,
				status.pngxVersion(),
				status.serverOs(),
				status.installType(),
				(storage == null) ? null : new Storage(storage.total(), storage.available()),
				(database == null) ? null : new Database(database.type(), database.status(), database.error(),
						(database.migrationStatus() == null) ? null : database.migrationStatus().latestMigration(),
						(database.migrationStatus() == null || database.migrationStatus().unappliedMigrations() == null)
								? List.of() : database.migrationStatus().unappliedMigrations()),
				(tasks == null) ? null : new Tasks(tasks.redisStatus(), tasks.redisError(), tasks.celeryStatus(),
						(tasks.summary() == null) ? null
								: new TaskSummaryInfo(tasks.summary().days(), tasks.summary().totalCount(),
										tasks.summary().pendingCount(), tasks.summary().successCount(),
										tasks.summary().failureCount())),
				(index == null) ? null : new ComponentStatus(index.status(), index.error(), index.lastModified()),
				(classifier == null) ? null
						: new ComponentStatus(classifier.status(), classifier.error(), classifier.lastTrained()),
				(sanityCheck == null) ? null
						: new ComponentStatus(sanityCheck.status(), sanityCheck.error(), sanityCheck.lastRun()));
	}

}
