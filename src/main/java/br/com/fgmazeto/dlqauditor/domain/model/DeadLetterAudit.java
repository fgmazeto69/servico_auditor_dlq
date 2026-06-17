package br.com.fgmazeto.dlqauditor.domain.model;

import java.time.Instant;
import java.util.UUID;

public record DeadLetterAudit(
	UUID errorId,
	String queueName,
	String payload,
	Instant timestamp,
	AuditStatus status,
	Severity severity,
	String originalMessageId,
	String originalError
) {
	public static DeadLetterAudit pendingAnalysis(
			String queueName,
			String payload,
			Instant timestamp,
			Severity severity,
			String originalMessageId,
			String originalError
	) {
		return new DeadLetterAudit(
				UUID.randomUUID(),
				queueName,
				payload,
				timestamp,
				AuditStatus.PENDING_ANALYSIS,
				severity,
				originalMessageId,
				originalError
		);
	}
}

