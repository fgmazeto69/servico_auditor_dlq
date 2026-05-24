package br.com.fgmazeto.dlqauditor.adapter.out.persistence;

import org.springframework.stereotype.Repository;

import br.com.fgmazeto.dlqauditor.domain.model.DeadLetterAudit;
import br.com.fgmazeto.dlqauditor.domain.port.DeadLetterAuditRepository;

@Repository
public class DeadLetterAuditPersistenceAdapter implements DeadLetterAuditRepository {
	private final JpaDeadLetterAuditRepository jpaRepository;
	private final DeadLetterAuditMapper mapper;

	public DeadLetterAuditPersistenceAdapter(JpaDeadLetterAuditRepository jpaRepository, DeadLetterAuditMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	@Override
	public DeadLetterAudit save(DeadLetterAudit audit) {
		DeadLetterAuditEntity saved = jpaRepository.save(mapper.toEntity(audit));
		return mapper.toDomain(saved);
	}
}
