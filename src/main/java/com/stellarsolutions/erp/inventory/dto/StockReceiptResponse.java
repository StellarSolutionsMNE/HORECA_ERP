/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 1, 2026
 */
package com.stellarsolutions.erp.inventory.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.stellarsolutions.erp.inventory.StockMovement;

public record StockReceiptResponse(
		Long id,
		Long companyId,
		Long articleId,
		UUID operationId,
		BigDecimal quantity,
		OffsetDateTime recordedAt
) {

	public static StockReceiptResponse from(StockMovement movement) {
		return new StockReceiptResponse(
				movement.getId(),
				movement.getCompanyId(),
				movement.getArticleId(),
				movement.getOperationId(),
				movement.getQuantityDelta(),
				movement.getRecordedAt());
	}
}
