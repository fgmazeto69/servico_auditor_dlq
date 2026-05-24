package br.com.fgmazeto.dlqauditor.adapter.out.persistence;

import java.time.Instant;
import java.util.UUID;

import br.com.fgmazeto.dlqauditor.domain.model.AuditStatus;
import br.com.fgmazeto.dlqauditor.domain.model.Severity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "dead_letter_audits")
public class DeadLetterAuditEntity {
	@Id
	@Column(name = "error_id", nullable = false, updatable = false)
	private UUID errorId;

	@Column(name = "queue_name", nullable = false)
	private String queueName;

	@Lob
	@Column(name = "payload", nullable = false)
	private String payload;

	@Column(name = "registered_at", nullable = false)
	private Instant timestamp;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false)
	private AuditStatus status;

	@Enumerated(EnumType.STRING)
	@Column(name = "severity", nullable = false)
	private Severity severity;

	@Column(name = "original_message_id")
	private String originalMessageId;

	@Lob
	@Column(name = "original_error")
	private String originalError;

	protected DeadLetterAuditEntity() {
	}

	public DeadLetterAuditEntity(
			UUID errorId,
			String queueName,
			String payload,
			Instant timestamp,
			AuditStatus status,
			Severity severity,
			String originalMessageId,
			String originalError
	) {
		this.errorId = errorId;
		this.queueName = queueName;
		this.payload = payload;
		this.timestamp = timestamp;
		this.status = status;
		this.severity = severity;
		this.originalMessageId = originalMessageId;
		this.originalError = originalError;
	}

	public UUID getErrorId() {
		return errorId;
	}

	public String getQueueName() {
		return queueName;
	}

	public String getPayload() {
		return payload;
	}

	public Instant getTimestamp() {
		return timestamp;
	}

	public AuditStatus getStatus() {
		return status;
	}

	public Severity getSeverity() {
		return severity;
	}

	public String getOriginalMessageId() {
		return originalMessageId;
	}

	public String getOriginalError() {
		return originalError;
	}
}
