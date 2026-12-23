/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@Profile("inventory-local")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
public class LocalAuthenticationConfig {

	private static final String CURRENT_USER_PATH = "/api/auth/me";
	private static final String CURRENT_MEMBERSHIP_PATH = "/api/companies/{companyId}/membership/me";
	private static final String ARTICLES_PATH = "/api/companies/{companyId}/articles";
	private static final String WAREHOUSES_PATH = "/api/companies/{companyId}/warehouses";
	private static final String ARTICLE_STOCK_PATH = ARTICLES_PATH + "/{articleId}/stock";
	private static final String STOCK_OVERVIEW_PATH = "/api/companies/{companyId}/stock-balances";
	private static final String STOCK_MOVEMENT_HISTORY_PATH = ARTICLES_PATH + "/{articleId}/stock-movements";
	private static final String STOCK_RECEIPT_PATH = "/api/companies/{companyId}/stock-receipts/{operationId}";
	private static final String STOCK_ISSUE_PATH = "/api/companies/{companyId}/stock-issues/{operationId}";
	private static final String STOCK_ADJUSTMENT_PATH = "/api/companies/{companyId}/stock-adjustments/{operationId}";
	private static final String MEMBERSHIPS_PATH = "/api/companies/{companyId}/memberships";
	private static final String MEMBERSHIP_PATH = MEMBERSHIPS_PATH + "/{membershipId}";

	@Bean
	public SecurityFilterChain localAuthenticationFilterChain(
			HttpSecurity http,
			AppUserDetailsService userDetailsService,
			PasswordEncoder passwordEncoder) throws Exception {

		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
		provider.setPasswordEncoder(passwordEncoder);

		String[] inventoryReadPaths = {
				ARTICLES_PATH,
				WAREHOUSES_PATH,
				ARTICLE_STOCK_PATH,
				STOCK_OVERVIEW_PATH,
				STOCK_MOVEMENT_HISTORY_PATH
		};

		String[] inventoryWritePaths = {
				ARTICLES_PATH,
				WAREHOUSES_PATH,
				STOCK_RECEIPT_PATH,
				STOCK_ISSUE_PATH,
				STOCK_ADJUSTMENT_PATH
		};

		return http
				.securityMatchers(matchers -> matchers
						.requestMatchers(CURRENT_USER_PATH, CURRENT_MEMBERSHIP_PATH, MEMBERSHIPS_PATH, MEMBERSHIP_PATH)
						.requestMatchers(HttpMethod.GET, inventoryReadPaths)
						.requestMatchers(HttpMethod.HEAD, inventoryReadPaths)
						.requestMatchers(HttpMethod.POST, inventoryWritePaths))
				.authenticationManager(new ProviderManager(provider))
				.authorizeHttpRequests(requests -> requests
						.requestMatchers(HttpMethod.GET, CURRENT_USER_PATH, CURRENT_MEMBERSHIP_PATH, MEMBERSHIPS_PATH)
						.authenticated()
						.requestMatchers(HttpMethod.HEAD, MEMBERSHIPS_PATH).authenticated()
						.requestMatchers(HttpMethod.POST, MEMBERSHIPS_PATH).authenticated()
						.requestMatchers(HttpMethod.PUT, MEMBERSHIP_PATH).authenticated()
						.requestMatchers(HttpMethod.GET, inventoryReadPaths).authenticated()
						.requestMatchers(HttpMethod.HEAD, inventoryReadPaths).authenticated()
						.requestMatchers(HttpMethod.POST, inventoryWritePaths).authenticated()
						.anyRequest().denyAll())
				.csrf(csrf -> csrf.spa())
				.sessionManagement(session -> session
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.httpBasic(Customizer.withDefaults())
				.build();
	}
}