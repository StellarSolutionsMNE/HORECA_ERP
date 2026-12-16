/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 3, 2026
 */
package com.stellarsolutions.erp.inventory;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Slice;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stellarsolutions.erp.company.CompanyAccessService;
import com.stellarsolutions.erp.inventory.dto.StockMovementResponse;
import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
public class StockMovementHistoryController {

	private final StockMovementHistoryService historyService;
	private final CompanyAccessService companyAccessService;

	public StockMovementHistoryController(
			StockMovementHistoryService historyService,
			CompanyAccessService companyAccessService) {
		this.historyService = historyService;
		this.companyAccessService = companyAccessService;
	}

	@GetMapping("/api/companies/{companyId}/articles/{articleId}/stock-movements")
	@SecurityRequirement(name = "localBasicAuth")
	public StockMovementHistoryResponse getHistory(
			@PathVariable("companyId") long companyId,
			@PathVariable("articleId") long articleId,
			@AuthenticationPrincipal AppUserPrincipal principal,
			@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "size", defaultValue = "20") int size) {
		companyAccessService.requireActiveRole(companyId, principal.getUserId());
		Slice<StockMovementResponse> history = historyService.getHistory(companyId, articleId, page, size);

		return new StockMovementHistoryResponse(
				history.getContent(),
				history.getNumber(),
				history.getSize(),
				history.hasNext());
	}

	public record StockMovementHistoryResponse(
			List<StockMovementResponse> content,
			int page,
			int size,
			boolean hasNext
	) {
	}
}