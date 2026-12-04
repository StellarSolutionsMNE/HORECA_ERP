/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 4, 2026
 */
package com.stellarsolutions.erp.inventory.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdjustStockRequest(
		@NotNull @Positive Long articleId,
		@NotNull @Digits(integer = 15, fraction = 3) BigDecimal quantityDelta,
		@NotBlank @Size(max = 255) String reason
) {
}