/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 15, 2026
 */
package com.stellarsolutions.erp.company;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.company.CompanyMembershipService.MemberResponse;
import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@RequestMapping("/api/companies/{companyId}/memberships")
@SecurityRequirement(name = "localBasicAuth")
public class CompanyMembershipController {

	private final CompanyMembershipService membershipService;

	public CompanyMembershipController(CompanyMembershipService membershipService) {
		this.membershipService = membershipService;
	}

	@GetMapping
	public List<MemberResponse> list(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal) {
		return membershipService.list(companyId, principal.getUserId());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public MemberResponse add(
			@PathVariable("companyId") long companyId,
			@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @RequestBody AddMembershipRequest request) {
		return membershipService.add(companyId, principal.getUserId(), request.email(), request.role());
	}

	@PutMapping("/{membershipId}")
	public MemberResponse update(
			@PathVariable("companyId") long companyId,
			@PathVariable("membershipId") long membershipId,
			@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @RequestBody UpdateMembershipRequest request) {
		return membershipService.update(
				companyId, principal.getUserId(), membershipId, request.role(), request.active());
	}

	public record AddMembershipRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotNull Role role
	) {
	}

	public record UpdateMembershipRequest(
			@NotNull Role role,
			@NotNull Boolean active
	) {
	}
}