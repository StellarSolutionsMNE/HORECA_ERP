/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 2, 2026
 */
package com.stellarsolutions.erp.inventory;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.inventory.article.ArticleRepository;
import com.stellarsolutions.erp.inventory.dto.StockMovementResponse;

@Service
public class StockMovementHistoryService {

	private static final int MAX_PAGE_SIZE = 100;

	private final ArticleRepository articleRepository;
	private final StockMovementRepository stockMovementRepository;

	public StockMovementHistoryService(
			ArticleRepository articleRepository,
			StockMovementRepository stockMovementRepository) {
		this.articleRepository = articleRepository;
		this.stockMovementRepository = stockMovementRepository;
	}

	@Transactional(readOnly = true)
	public Slice<StockMovementResponse> getHistory(
			long companyId, long articleId, int page, int size) {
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

		articleRepository.findById(articleId)
				.filter(article -> article.getCompany().getId().equals(companyId))
				.filter(article -> article.getCompany().isActive())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Artikal nije pronađen u aktivnoj firmi."));

		return stockMovementRepository
				.findAllByCompanyIdAndArticleIdOrderByRecordedAtDescIdDesc(
						companyId, articleId, pageRequest)
				.map(StockMovementResponse::from);
	}
}