/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 2, 2026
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

import com.stellarsolutions.erp.inventory.dto.IssueStockRequest;
import com.stellarsolutions.erp.inventory.dto.StockIssueResponse;

import jakarta.validation.Valid;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@RequestMapping("/api/companies/{companyId}/stock-issues")
public class StockIssueController {

	private final StockIssueService stockIssueService;

	public StockIssueController(StockIssueService stockIssueService) {
		this.stockIssueService = stockIssueService;
	}

	@PostMapping("/{operationId}")
	public StockIssueResponse issue(
			@PathVariable("companyId") long companyId,
			@PathVariable("operationId") UUID operationId,
			@Valid @RequestBody IssueStockRequest request) {
		return stockIssueService.issue(companyId, operationId, request);
	}
}