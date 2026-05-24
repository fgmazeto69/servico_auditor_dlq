package br.com.fgmazeto.dlqauditor.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.fgmazeto.dlqauditor.domain.model.DeadLetterAudit;
import br.com.fgmazeto.dlqauditor.domain.model.FailedOrderEvent;
import br.com.fgmazeto.dlqauditor.domain.model.Severity;
import br.com.fgmazeto.dlqauditor.domain.port.DeadLetterAuditRepository;
import br.com.fgmazeto.dlqauditor.domain.service.SeverityClassifier;

@Service
public class RegisterDeadLetterMessageUseCase {
	private final DeadLetterAuditRepository repository;
	private final SeverityClassifier severityClassifier;
	private final ObjectMapper objectMapper;
	private final Clock clock;

	public RegisterDeadLetterMessageUseCase(
			DeadLetterAuditRepository repository,
			SeverityClassifier severityClassifier,
			ObjectMapper objectMapper,
			Clock clock
	) {
		this.repository = repository;
		this.severityClassifier = severityClassifier;
		this.objectMapper = objectMapper;
		this.clock = clock;
	}

	@Transactional
	public DeadLetterAudit execute(RegisterDeadLetterMessageCommand command) {
		FailedOrderEvent event = readPayload(command.payload());
		Severity severity = severityClassifier.classify(event.totalAmount());

		DeadLetterAudit audit = DeadLetterAudit.pendingAnalysis(
				command.sourceQueueName(),
				command.payload(),
				clock.instant(),
				severity,
				command.originalMessageId(),
				command.originalError()
		);

		return repository.save(audit);
	}

	private FailedOrderEvent readPayload(String payload) {
		try {
			return objectMapper.readValue(payload, FailedOrderEvent.class);
		} catch (JsonProcessingException exception) {
			throw new InvalidDeadLetterPayloadException("Nao foi possivel interpretar o payload da DLQ.", exception);
		}
	}
}
