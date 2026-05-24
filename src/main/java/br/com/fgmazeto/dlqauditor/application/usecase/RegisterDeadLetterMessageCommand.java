package br.com.fgmazeto.dlqauditor.application.usecase;

public record RegisterDeadLetterMessageCommand(
	String sourceQueueName,
	String payload,
	String originalMessageId,
	String originalError
) {
}
