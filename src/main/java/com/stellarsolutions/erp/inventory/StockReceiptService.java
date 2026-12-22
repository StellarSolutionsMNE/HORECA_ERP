/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 1, 2026
 */
package com.stellarsolutions.erp.inventory;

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
import com.stellarsolutions.erp.inventory.dto.ReceiveStockRequest;
import com.stellarsolutions.erp.inventory.dto.StockReceiptResponse;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class StockReceiptService {

	private final CompanyRepository companyRepository;
	private final ArticleRepository articleRepository;
	private final StockMovementRepository stockMovementRepository;
	private final Validator validator;
	private final TransactionTemplate transactions;

	public StockReceiptService(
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

	public StockReceiptResponse receive(
			long companyId, UUID operationId, ReceiveStockRequest request) {
		if (operationId == null || request == null) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "ID operacije i podaci o prijemu su obavezni.");
		}

		var violations = validator.validate(request);
		if (!violations.isEmpty()) {
			throw new ConstraintViolationException(violations);
		}

		try {
			return transactions.execute(status -> receiveInTransaction(
					companyId, operationId, request));
		} catch (DataIntegrityViolationException failure) {
			// Drugi zahtjev je možda već upisao isti prijem.
			StockMovement existing = stockMovementRepository
					.findByCompanyIdAndOperationId(companyId, operationId)
					.orElseThrow(() -> failure);
			return responseForRepeat(existing, request);
		}
	}

	private StockReceiptResponse receiveInTransaction(
			long companyId, UUID operationId, ReceiveStockRequest request) {
		companyRepository.findById(companyId)
				.filter(Company::isActive)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Aktivna firma nije pronađena."));

		var existing = stockMovementRepository.findByCompanyIdAndOperationId(
				companyId, operationId);
		if (existing.isPresent()) {
			return responseForRepeat(existing.get(), request);
		}

		Article article = articleRepository.findById(request.articleId())
				.filter(candidate -> candidate.getCompany().getId().equals(companyId))
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "Artikal nije pronađen u ovoj firmi."));

		if (!article.isActive()) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Artikal nije aktivan.");
		}

		StockMovement movement = StockMovement.receipt(
				companyId, article.getId(), operationId, request.quantity());

		return StockReceiptResponse.from(stockMovementRepository.saveAndFlush(movement));
	}

	private StockReceiptResponse responseForRepeat(
			StockMovement existing,
			ReceiveStockRequest request) {

		if (!"RECEIPT".equals(existing.getMovementType())
				|| !existing.getArticleId().equals(request.articleId())
				|| existing.getQuantityDelta()
						.compareTo(request.quantity()) != 0) {

			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"ID operacije je već iskorišćen za drugi zahtjev.");
		}

		return StockReceiptResponse.from(existing);
	}
}
