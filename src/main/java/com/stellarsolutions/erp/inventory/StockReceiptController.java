/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 1, 2026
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

import com.stellarsolutions.erp.inventory.dto.ReceiveStockRequest;
import com.stellarsolutions.erp.inventory.dto.StockReceiptResponse;

import jakarta.validation.Valid;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@RequestMapping("/api/companies/{companyId}/stock-receipts")
public class StockReceiptController {

	private final StockReceiptService stockReceiptService;

	public StockReceiptController(StockReceiptService stockReceiptService) {
		this.stockReceiptService = stockReceiptService;
	}

	@PostMapping("/{operationId}")
	public StockReceiptResponse receive(
			@PathVariable("companyId") long companyId,
			@PathVariable("operationId") UUID operationId,
			@Valid @RequestBody ReceiveStockRequest request) {
		return stockReceiptService.receive(companyId, operationId, request);
	}
}
