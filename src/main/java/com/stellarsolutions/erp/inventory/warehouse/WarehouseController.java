/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 23, 2026
 */
package com.stellarsolutions.erp.inventory.warehouse;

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

import com.stellarsolutions.erp.inventory.warehouse.dto.CreateWarehouseRequest;
import com.stellarsolutions.erp.inventory.warehouse.dto.WarehouseResponse;
import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@RequestMapping("/api/companies/{companyId}/warehouses")
@SecurityRequirement(name = "localBasicAuth")
public class WarehouseController {

	private final WarehouseService service;

	public WarehouseController(WarehouseService service) {
		this.service = service;
	}

	@GetMapping
	public List<WarehouseResponse> list(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal) {

		return service.list(
				companyId,
				principal.getUserId());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public WarehouseResponse create(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @RequestBody CreateWarehouseRequest request) {

		return service.create(
				companyId,
				principal.getUserId(),
				request);
	}
}