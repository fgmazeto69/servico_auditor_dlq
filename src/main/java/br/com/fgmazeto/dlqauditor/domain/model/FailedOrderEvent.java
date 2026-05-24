package br.com.fgmazeto.dlqauditor.domain.model;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FailedOrderEvent(
	String zipCode,
	Long customerId,
	List<OrderItem> orderItems,
	String origin,
	Instant occurredAt
) {
	public int totalAmount() {
		if (orderItems == null) {
			return 0;
		}

		return orderItems.stream()
				.mapToInt(OrderItem::safeAmount)
				.sum();
	}
}
