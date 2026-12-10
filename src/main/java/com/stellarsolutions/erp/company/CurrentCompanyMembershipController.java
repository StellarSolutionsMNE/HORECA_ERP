/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.company;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
public class CurrentCompanyMembershipController {

	private final CompanyAccessService companyAccessService;

	public CurrentCompanyMembershipController(CompanyAccessService companyAccessService) {
		this.companyAccessService = companyAccessService;
	}

	@GetMapping("/api/companies/{companyId}/membership/me")
	@SecurityRequirement(name = "localBasicAuth")
	public CurrentMembershipResponse currentMembership(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal) {
		long userId = principal.getUserId();
		Role role = companyAccessService.requireActiveRole(companyId, userId);

		return new CurrentMembershipResponse(companyId, userId, role);
	}

	public record CurrentMembershipResponse(
			long companyId,
			long userId,
			Role role
	) {
	}
}