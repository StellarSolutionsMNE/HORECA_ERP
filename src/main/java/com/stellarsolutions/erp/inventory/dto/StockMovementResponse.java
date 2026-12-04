/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 2, 2026
 */
package com.stellarsolutions.erp.inventory.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.stellarsolutions.erp.inventory.StockMovement;

public record StockMovementResponse(
		Long id,
		Long companyId,
		Long articleId,
		UUID operationId,
		String movementType,
		BigDecimal quantityDelta,
		OffsetDateTime recordedAt,
		@JsonInclude(JsonInclude.Include.NON_NULL) String adjustmentReason
) {

	public static StockMovementResponse from(StockMovement movement) {
		return new StockMovementResponse(
				movement.getId(),
				movement.getCompanyId(),
				movement.getArticleId(),
				movement.getOperationId(),
				movement.getMovementType(),
				movement.getQuantityDelta(),
				movement.getRecordedAt(),
				movement.getAdjustmentReason());
	}
}