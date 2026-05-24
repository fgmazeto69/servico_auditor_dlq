package br.com.fgmazeto.dlqauditor.application.usecase;

public class InvalidDeadLetterPayloadException extends RuntimeException {
	public InvalidDeadLetterPayloadException(String message, Throwable cause) {
		super(message, cause);
	}
}
