package br.com.fgmazeto.dlqauditor.domain.port;

import br.com.fgmazeto.dlqauditor.domain.model.DeadLetterAudit;

public interface DeadLetterAuditRepository {
	DeadLetterAudit save(DeadLetterAudit audit);
}
