package br.com.fgmazeto.dlqauditor.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaDeadLetterAuditRepository extends JpaRepository<DeadLetterAuditEntity, UUID> {
}
