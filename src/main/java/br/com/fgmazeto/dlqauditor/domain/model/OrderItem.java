package br.com.fgmazeto.dlqauditor.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderItem(
	Integer sku,
	Integer amount
) {
	public int safeAmount() {
		return amount == null ? 0 : amount;
	}
}
