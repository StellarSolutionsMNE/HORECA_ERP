/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Nov 25, 2026
 */
package com.stellarsolutions.erp.inventory.article;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.company.CompanyAccessService;
import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.inventory.StockBalanceService;
import com.stellarsolutions.erp.inventory.article.dto.ArticleResponse;
import com.stellarsolutions.erp.inventory.article.dto.CreateArticleRequest;
import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@RequestMapping("/api/companies/{companyId}/articles")
public class ArticleController {

	private final ArticleService articleService;
	private final StockBalanceService stockBalanceService;
	private final CompanyAccessService companyAccessService;

	public ArticleController(
			ArticleService articleService,
			StockBalanceService stockBalanceService,
			CompanyAccessService companyAccessService) {
		this.articleService = articleService;
		this.stockBalanceService = stockBalanceService;
		this.companyAccessService = companyAccessService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@SecurityRequirement(name = "localBasicAuth")
	public ArticleResponse create(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @RequestBody CreateArticleRequest request) {
		Role role = companyAccessService.requireActiveRole(companyId, principal.getUserId());
		if (role != Role.OWNER && role != Role.ADMIN) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN, "Kreiranje artikla zahtijeva ulogu OWNER ili ADMIN.");
		}

		return articleService.create(companyId, request);
	}

	@GetMapping
	@SecurityRequirement(name = "localBasicAuth")
	public List<ArticleResponse> listByCompany(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal) {
		companyAccessService.requireActiveRole(companyId, principal.getUserId());
		return articleService.listByCompany(companyId);
	}

	@GetMapping("/{articleId}/stock")
	@SecurityRequirement(name = "localBasicAuth")
	public StockBalanceService.StockBalance getStock(
			@PathVariable("companyId") long companyId,
			@PathVariable("articleId") long articleId,
			@AuthenticationPrincipal AppUserPrincipal principal) {
		companyAccessService.requireActiveRole(companyId, principal.getUserId());
		return stockBalanceService.getBalance(companyId, articleId);
	}
}