/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 3, 2026
 */
package com.stellarsolutions.erp.inventory;

import java.math.BigDecimal;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.company.Company;
import com.stellarsolutions.erp.company.CompanyRepository;
import com.stellarsolutions.erp.inventory.article.ArticleRepository;

@Service
public class StockOverviewService {

	private static final int MAX_PAGE_SIZE = 100;

	private final CompanyRepository companyRepository;
	private final ArticleRepository articleRepository;

	public StockOverviewService(
			CompanyRepository companyRepository,
			ArticleRepository articleRepository) {
		this.companyRepository = companyRepository;
		this.articleRepository = articleRepository;
	}

	@Transactional(readOnly = true)
	public Slice<StockOverviewItem> getOverview(long companyId, int page, int size) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"Broj stranice mora biti 0 ili veći, a veličina od 1 do "
							+ MAX_PAGE_SIZE + ".");
		}

		PageRequest pageRequest = PageRequest.of(page, size);
		if (pageRequest.getOffset() > Integer.MAX_VALUE) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "Broj stranice je izvan podržanog opsega.");
		}

		companyRepository.findById(companyId)
				.filter(Company::isActive)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Aktivna firma nije pronađena."));

		return articleRepository.findStockOverview(companyId, pageRequest)
				.map(row -> new StockOverviewItem(
						row.getArticleId(),
						row.getCode(),
						row.getName(),
						row.getUnitOfMeasure(),
						row.isActive(),
						row.getQuantity()));
	}

	public record StockOverviewItem(
			Long articleId,
			String code,
			String name,
			String unitOfMeasure,
			boolean active,
			BigDecimal quantity
	) {
	}
}