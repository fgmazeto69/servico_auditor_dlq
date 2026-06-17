package br.com.fgmazeto.dlqauditor.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.json.JsonMapper;

import br.com.fgmazeto.dlqauditor.domain.model.AuditStatus;
import br.com.fgmazeto.dlqauditor.domain.model.DeadLetterAudit;
import br.com.fgmazeto.dlqauditor.domain.model.Severity;
import br.com.fgmazeto.dlqauditor.domain.port.DeadLetterAuditRepository;
import br.com.fgmazeto.dlqauditor.domain.service.SeverityClassifier;

class RegisterDeadLetterMessageUseCaseTest {
	private static final Instant FIXED_TIME = Instant.parse("2026-05-07T14:30:00Z");

	private final InMemoryDeadLetterAuditRepository repository = new InMemoryDeadLetterAuditRepository();
	private final RegisterDeadLetterMessageUseCase useCase = new RegisterDeadLetterMessageUseCase(
			repository,
			new SeverityClassifier(),
			JsonMapper.builder().findAndAddModules().build(),
			Clock.fixed(FIXED_TIME, ZoneOffset.UTC)
	);

	@Test
	void shouldPersistAuditRecordWithHighSeverity() {
		String payload = """
				{
				  "zipCode": "80010000",
				  "customerId": 1,
				  "orderItems": [
				    { "sku": 1, "amount": 80 },
				    { "sku": 2, "amount": 30 }
				  ],
				  "origin": "SQS_QUEUE",
				  "occurredAt": "2024-05-20T14:30:00Z"
				}
				""";

		DeadLetterAudit audit = useCase.execute(new RegisterDeadLetterMessageCommand(
				"T02N_seu_nome_original",
				payload,
				"message-123",
				"IllegalStateException: product not found"
		));

		assertThat(audit.errorId()).isNotNull();
		assertThat(audit.queueName()).isEqualTo("T02N_seu_nome_original");
		assertThat(audit.payload()).isEqualTo(payload);
		assertThat(audit.timestamp()).isEqualTo(FIXED_TIME);
		assertThat(audit.status()).isEqualTo(AuditStatus.PENDING_ANALYSIS);
		assertThat(audit.severity()).isEqualTo(Severity.HIGH);
		assertThat(audit.originalMessageId()).isEqualTo("message-123");
		assertThat(audit.originalError()).isEqualTo("IllegalStateException: product not found");
		assertThat(repository.savedAudit).isEqualTo(audit);
	}

	@Test
	void shouldPersistAuditRecordWhenPayloadCannotBeParsed() {
		String payload = "{ \"orderItems\": [";

		DeadLetterAudit audit = useCase.execute(new RegisterDeadLetterMessageCommand(
				"T02N_seu_nome_original",
				payload,
				"message-456",
				"RuntimeException: original processing failed"
		));

		assertThat(audit.errorId()).isNotNull();
		assertThat(audit.queueName()).isEqualTo("T02N_seu_nome_original");
		assertThat(audit.payload()).isEqualTo(payload);
		assertThat(audit.timestamp()).isEqualTo(FIXED_TIME);
		assertThat(audit.status()).isEqualTo(AuditStatus.PENDING_ANALYSIS);
		assertThat(audit.severity()).isEqualTo(Severity.HIGH);
		assertThat(audit.originalMessageId()).isEqualTo("message-456");
		assertThat(audit.originalError())
				.contains("RuntimeException: original processing failed")
				.contains("Nao foi possivel interpretar o payload da DLQ.");
		assertThat(repository.savedAudit).isEqualTo(audit);
	}

	private static class InMemoryDeadLetterAuditRepository implements DeadLetterAuditRepository {
		private DeadLetterAudit savedAudit;

		@Override
		public DeadLetterAudit save(DeadLetterAudit audit) {
			this.savedAudit = audit;
			return audit;
		}
	}
}
