/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 4, 2026
 */
package com.stellarsolutions.erp.inventory;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.company.Company;
import com.stellarsolutions.erp.company.CompanyRepository;
import com.stellarsolutions.erp.inventory.article.Article;
import com.stellarsolutions.erp.inventory.article.ArticleRepository;
import com.stellarsolutions.erp.inventory.dto.AdjustStockRequest;
import com.stellarsolutions.erp.inventory.dto.StockMovementResponse;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class StockAdjustmentService {

	private final CompanyRepository companyRepository;
	private final ArticleRepository articleRepository;
	private final StockMovementRepository stockMovementRepository;
	private final Validator validator;
	private final TransactionTemplate transactions;

	public StockAdjustmentService(
			CompanyRepository companyRepository,
			ArticleRepository articleRepository,
			StockMovementRepository stockMovementRepository,
			Validator validator,
			PlatformTransactionManager transactionManager) {
		this.companyRepository = companyRepository;
		this.articleRepository = articleRepository;
		this.stockMovementRepository = stockMovementRepository;
		this.validator = validator;
		this.transactions = new TransactionTemplate(transactionManager);
	}

	public StockMovementResponse adjust(
			long companyId, UUID operationId, AdjustStockRequest request) {
		Objects.requireNonNull(operationId, "ID operacije je obavezan.");
		Objects.requireNonNull(request, "Zahtjev je obavezan.");

		var violations = validator.validate(request);
		if (!violations.isEmpty()) {
			throw new ConstraintViolationException(violations);
		}
		if (request.quantityDelta().signum() == 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "Korekcija mora promijeniti stanje zalihe.");
		}

		try {
			return transactions.execute(
					status -> adjustInTransaction(companyId, operationId, request));
		} catch (DataIntegrityViolationException exception) {
			return stockMovementRepository.findByCompanyIdAndOperationId(companyId, operationId)
					.map(movement -> replay(movement, request))
					.orElseThrow(() -> exception);
		}
	}

	private StockMovementResponse adjustInTransaction(
			long companyId, UUID operationId, AdjustStockRequest request) {
		companyRepository.findById(companyId)
				.filter(Company::isActive)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Aktivna firma nije pronađena."));

		var existing = stockMovementRepository.findByCompanyIdAndOperationId(companyId, operationId);
		if (existing.isPresent()) {
			return replay(existing.get(), request);
		}

		long articleId = request.articleId();
		articleRepository.findById(articleId)
				.filter(article -> article.getCompany().getId().equals(companyId))
				.filter(Article::isActive)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Aktivan artikal nije pronađen u ovoj firmi."));

		stockMovementRepository.lockArticleForIssue(articleId);

		var existingAfterLock = stockMovementRepository.findByCompanyIdAndOperationId(companyId, operationId);
		if (existingAfterLock.isPresent()) {
			return replay(existingAfterLock.get(), request);
		}

		BigDecimal quantityDelta = request.quantityDelta();
		BigDecimal available = stockMovementRepository.sumQuantityByCompanyAndArticle(companyId, articleId);

		if (available.add(quantityDelta).signum() < 0) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Korekcija bi spustila zalihu ispod nule.");
		}

		StockMovement movement = StockMovement.adjustment(
				companyId, articleId, operationId, quantityDelta, request.reason());
		return StockMovementResponse.from(stockMovementRepository.saveAndFlush(movement));
	}

	private StockMovementResponse replay(
			StockMovement movement, AdjustStockRequest request) {
		if (!"ADJUSTMENT".equals(movement.getMovementType())
				|| !movement.getArticleId().equals(request.articleId())
				|| movement.getQuantityDelta().compareTo(request.quantityDelta()) != 0
				|| !request.reason().strip().equals(movement.getAdjustmentReason())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "ID operacije je već iskorišćen za drugi zahtjev.");
		}

		return StockMovementResponse.from(movement);
	}
}