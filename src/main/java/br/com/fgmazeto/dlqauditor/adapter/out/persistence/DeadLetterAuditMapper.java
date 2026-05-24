package br.com.fgmazeto.dlqauditor.adapter.out.persistence;

import org.springframework.stereotype.Component;

import br.com.fgmazeto.dlqauditor.domain.model.DeadLetterAudit;

@Component
public class DeadLetterAuditMapper {
	public DeadLetterAuditEntity toEntity(DeadLetterAudit audit) {
		return new DeadLetterAuditEntity(
				audit.errorId(),
				audit.queueName(),
				audit.payload(),
				audit.timestamp(),
				audit.status(),
				audit.severity(),
				audit.originalMessageId(),
				audit.originalError()
		);
	}

	public DeadLetterAudit toDomain(DeadLetterAuditEntity entity) {
		return new DeadLetterAudit(
				entity.getErrorId(),
				entity.getQueueName(),
				entity.getPayload(),
				entity.getTimestamp(),
				entity.getStatus(),
				entity.getSeverity(),
				entity.getOriginalMessageId(),
				entity.getOriginalError()
		);
	}
}
