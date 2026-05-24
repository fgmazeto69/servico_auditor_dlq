package br.com.fgmazeto.dlqauditor.domain.service;

import org.springframework.stereotype.Component;

import br.com.fgmazeto.dlqauditor.domain.model.Severity;

@Component
public class SeverityClassifier {
	public Severity classify(int totalAmount) {
		if (totalAmount > 100) {
			return Severity.HIGH;
		}

		if (totalAmount >= 50) {
			return Severity.MEDIUM;
		}

		return Severity.LOW;
	}
}
