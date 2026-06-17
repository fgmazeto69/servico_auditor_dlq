package br.com.fgmazeto.dlqauditor.application.usecase;

import java.time.Clock;
import java.util.Optional;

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
	private static final String INVALID_PAYLOAD_ERROR = "Nao foi possivel interpretar o payload da DLQ.";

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
		PayloadReadResult payloadReadResult = readPayload(command.payload());
		Severity severity = payloadReadResult.event()
				.map(event -> severityClassifier.classify(event.totalAmount()))
				.orElse(Severity.HIGH);

		DeadLetterAudit audit = DeadLetterAudit.pendingAnalysis(
				command.sourceQueueName(),
				command.payload(),
				clock.instant(),
				severity,
				command.originalMessageId(),
				resolveOriginalError(command.originalError(), payloadReadResult.error())
		);

		return repository.save(audit);
	}

	private PayloadReadResult readPayload(String payload) {
		try {
			return PayloadReadResult.valid(objectMapper.readValue(payload, FailedOrderEvent.class));
		} catch (JsonProcessingException exception) {
			return PayloadReadResult.invalid(INVALID_PAYLOAD_ERROR + " " + exception.getOriginalMessage());
		}
	}

	private String resolveOriginalError(String originalError, Optional<String> payloadError) {
		if (payloadError.isEmpty()) {
			return originalError;
		}

		if (originalError == null || originalError.isBlank()) {
			return payloadError.get();
		}

		return originalError + " | " + payloadError.get();
	}

	private record PayloadReadResult(Optional<FailedOrderEvent> event, Optional<String> error) {
		private static PayloadReadResult valid(FailedOrderEvent event) {
			return new PayloadReadResult(Optional.of(event), Optional.empty());
		}

		private static PayloadReadResult invalid(String error) {
			return new PayloadReadResult(Optional.empty(), Optional.of(error));
		}
	}
}
