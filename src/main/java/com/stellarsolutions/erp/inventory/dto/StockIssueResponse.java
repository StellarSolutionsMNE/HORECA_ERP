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

import com.stellarsolutions.erp.inventory.StockMovement;

public record StockIssueResponse(
		Long id,
		Long companyId,
		Long articleId,
		UUID operationId,
		BigDecimal quantity,
		OffsetDateTime recordedAt
) {

	public static StockIssueResponse from(StockMovement movement) {
		return new StockIssueResponse(
				movement.getId(),
				movement.getCompanyId(),
				movement.getArticleId(),
				movement.getOperationId(),
				movement.getQuantityDelta().negate(),
				movement.getRecordedAt());
	}
}