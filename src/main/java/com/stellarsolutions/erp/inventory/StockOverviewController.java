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
import com.stellarsolutions.erp.inventory.StockOverviewService.StockOverviewItem;
import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
public class StockOverviewController {

	private final StockOverviewService stockOverviewService;
	private final CompanyAccessService companyAccessService;

	public StockOverviewController(
			StockOverviewService stockOverviewService,
			CompanyAccessService companyAccessService) {
		this.stockOverviewService = stockOverviewService;
		this.companyAccessService = companyAccessService;
	}

	@GetMapping("/api/companies/{companyId}/stock-balances")
	@SecurityRequirement(name = "localBasicAuth")
	public StockOverviewResponse getOverview(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal,
			@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "size", defaultValue = "20") int size) {
		companyAccessService.requireActiveRole(companyId, principal.getUserId());
		Slice<StockOverviewItem> overview = stockOverviewService.getOverview(companyId, page, size);

		return new StockOverviewResponse(
				overview.getContent(),
				overview.getNumber(),
				overview.getSize(),
				overview.hasNext());
	}

	public record StockOverviewResponse(
			List<StockOverviewItem> content,
			int page,
			int size,
			boolean hasNext
	) {
	}
}