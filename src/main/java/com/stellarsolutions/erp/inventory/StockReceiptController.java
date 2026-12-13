/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 1, 2026
 */
package com.stellarsolutions.erp.inventory;

import java.util.Set;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.company.CompanyAccessService;
import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.inventory.dto.ReceiveStockRequest;
import com.stellarsolutions.erp.inventory.dto.StockReceiptResponse;
import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@RequestMapping("/api/companies/{companyId}/stock-receipts")
public class StockReceiptController {

	private static final Set<Role> RECEIPT_ROLES = Set.of(Role.OWNER, Role.ADMIN, Role.EMPLOYEE);

	private final StockReceiptService stockReceiptService;
	private final CompanyAccessService companyAccessService;

	public StockReceiptController(
			StockReceiptService stockReceiptService,
			CompanyAccessService companyAccessService) {
		this.stockReceiptService = stockReceiptService;
		this.companyAccessService = companyAccessService;
	}

	@PostMapping("/{operationId}")
	@SecurityRequirement(name = "localBasicAuth")
	public StockReceiptResponse receive(
			@PathVariable("companyId") long companyId,
			@PathVariable("operationId") UUID operationId,
			@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @RequestBody ReceiveStockRequest request) {

		Role role = companyAccessService.requireActiveRole(companyId, principal.getUserId());
		if (!RECEIPT_ROLES.contains(role)) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN, "Nemate dozvolu za prijem robe u ovoj firmi.");
		}

		return stockReceiptService.receive(companyId, operationId, request);
	}
}