/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 1, 2026
 */
package com.stellarsolutions.erp.inventory;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.inventory.article.Article;
import com.stellarsolutions.erp.inventory.article.ArticleRepository;

@Service
public class StockBalanceService {

	private final ArticleRepository articleRepository;
	private final StockMovementRepository stockMovementRepository;

	public StockBalanceService(
			ArticleRepository articleRepository,
			StockMovementRepository stockMovementRepository) {
		this.articleRepository = articleRepository;
		this.stockMovementRepository = stockMovementRepository;
	}

	@Transactional(readOnly = true)
	public StockBalance getBalance(long companyId, long articleId) {
		Article article = articleRepository.findById(articleId)
				.filter(candidate -> candidate.getCompany().getId().equals(companyId))
				.filter(candidate -> candidate.getCompany().isActive())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Artikal nije pronađen u aktivnoj firmi."));

		BigDecimal quantity = stockMovementRepository
				.sumQuantityByCompanyAndArticle(companyId, articleId);

		return new StockBalance(
				companyId,
				article.getId(),
				article.getCode(),
				article.getUnitOfMeasure(),
				quantity);
	}

	public record StockBalance(
			long companyId,
			long articleId,
			String code,
			String unitOfMeasure,
			BigDecimal quantity
	) {
	}
}