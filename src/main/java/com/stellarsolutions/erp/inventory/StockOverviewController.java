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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stellarsolutions.erp.inventory.StockOverviewService.StockOverviewItem;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
public class StockOverviewController {

	private final StockOverviewService stockOverviewService;

	public StockOverviewController(StockOverviewService stockOverviewService) {
		this.stockOverviewService = stockOverviewService;
	}

	@GetMapping("/api/companies/{companyId}/stock-balances")
	public StockOverviewResponse getOverview(
			@PathVariable("companyId") long companyId,
			@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "size", defaultValue = "20") int size) {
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