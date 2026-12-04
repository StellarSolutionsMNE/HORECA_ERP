/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 4, 2026
 */
package com.stellarsolutions.erp.inventory;

import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stellarsolutions.erp.inventory.dto.AdjustStockRequest;
import com.stellarsolutions.erp.inventory.dto.StockMovementResponse;

import jakarta.validation.Valid;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@RequestMapping("/api/companies/{companyId}/stock-adjustments")
public class StockAdjustmentController {

	private final StockAdjustmentService stockAdjustmentService;

	public StockAdjustmentController(StockAdjustmentService stockAdjustmentService) {
		this.stockAdjustmentService = stockAdjustmentService;
	}

	@PostMapping("/{operationId}")
	public StockMovementResponse adjust(
			@PathVariable("companyId") long companyId,
			@PathVariable("operationId") UUID operationId,
			@Valid @RequestBody AdjustStockRequest request) {
		return stockAdjustmentService.adjust(companyId, operationId, request);
	}
}
