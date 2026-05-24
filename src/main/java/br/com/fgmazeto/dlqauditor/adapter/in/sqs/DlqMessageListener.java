package br.com.fgmazeto.dlqauditor.adapter.in.sqs;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.com.fgmazeto.dlqauditor.application.usecase.RegisterDeadLetterMessageCommand;
import br.com.fgmazeto.dlqauditor.application.usecase.RegisterDeadLetterMessageUseCase;
import br.com.fgmazeto.dlqauditor.domain.model.DeadLetterAudit;
import io.awspring.cloud.sqs.annotation.SqsListener;
import io.awspring.cloud.sqs.listener.acknowledgement.Acknowledgement;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;

@Component
public class DlqMessageListener {
	private static final Logger LOGGER = LoggerFactory.getLogger(DlqMessageListener.class);
	private static final List<String> ERROR_ATTRIBUTE_CANDIDATES = List.of(
			"errorMessage",
			"exceptionMessage",
			"exception",
			"error",
			"failureReason",
			"originalError"
	);

	private final RegisterDeadLetterMessageUseCase registerDeadLetterMessageUseCase;
	private final String sourceQueueName;

	public DlqMessageListener(
			RegisterDeadLetterMessageUseCase registerDeadLetterMessageUseCase,
			@Value("${audit.queue.source-name}") String sourceQueueName
	) {
		this.registerDeadLetterMessageUseCase = registerDeadLetterMessageUseCase;
		this.sourceQueueName = sourceQueueName;
	}

	@SqsListener(value = "${audit.aws.sqs.dlq-name}", acknowledgementMode = "MANUAL")
	public void listen(String payload, Acknowledgement acknowledgement, Message originalMessage) {
		LOGGER.info("Mensagem recebida da DLQ. messageId={}", originalMessage.messageId());

		DeadLetterAudit audit = registerDeadLetterMessageUseCase.execute(new RegisterDeadLetterMessageCommand(
				sourceQueueName,
				payload,
				originalMessage.messageId(),
				extractOriginalError(originalMessage.messageAttributes())
		));

		acknowledgement.acknowledge();
		LOGGER.info(
				"Mensagem persistida no banco de auditoria e removida da DLQ. errorId={} severity={}",
				audit.errorId(),
				audit.severity()
		);
	}

	private String extractOriginalError(Map<String, MessageAttributeValue> messageAttributes) {
		return ERROR_ATTRIBUTE_CANDIDATES.stream()
				.map(messageAttributes::get)
				.filter(attribute -> attribute != null && attribute.stringValue() != null && !attribute.stringValue().isBlank())
				.map(MessageAttributeValue::stringValue)
				.findFirst()
				.or(() -> Optional.of("Erro original nao informado nos atributos da mensagem. Consultar logs do servico produtor."))
				.orElseThrow();
	}
}
