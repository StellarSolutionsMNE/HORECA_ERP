/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stellarsolutions.erp.security.AppUserDetailsService.AppUserPrincipal;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

@RestController
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@SecurityScheme(name = "localBasicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class CurrentUserController {

	@GetMapping("/api/auth/me")
	@SecurityRequirement(name = "localBasicAuth")
	public CurrentUserResponse currentUser(@AuthenticationPrincipal AppUserPrincipal principal) {
		return new CurrentUserResponse(principal.getUserId(), principal.getUsername());
	}

	public record CurrentUserResponse(
			long userId,
			String email
	) {
	}
}
