package br.com.fgmazeto.dlqauditor.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import br.com.fgmazeto.dlqauditor.domain.model.Severity;

class SeverityClassifierTest {
	private final SeverityClassifier classifier = new SeverityClassifier();

	@Test
	void shouldClassifyAsLowWhenAmountIsLessThan50() {
		assertThat(classifier.classify(49)).isEqualTo(Severity.LOW);
	}

	@Test
	void shouldClassifyAsMediumWhenAmountIsBetween50And100() {
		assertThat(classifier.classify(50)).isEqualTo(Severity.MEDIUM);
		assertThat(classifier.classify(100)).isEqualTo(Severity.MEDIUM);
	}

	@Test
	void shouldClassifyAsHighWhenAmountIsGreaterThan100() {
		assertThat(classifier.classify(101)).isEqualTo(Severity.HIGH);
	}
}
