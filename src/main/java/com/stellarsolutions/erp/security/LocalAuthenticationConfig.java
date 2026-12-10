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

	@Bean
	public SecurityFilterChain localAuthenticationFilterChain(
			HttpSecurity http,
			AppUserDetailsService userDetailsService,
			PasswordEncoder passwordEncoder) throws Exception {

		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
		provider.setPasswordEncoder(passwordEncoder);

		return http
				.securityMatcher(CURRENT_USER_PATH, CURRENT_MEMBERSHIP_PATH)
				.authenticationManager(new ProviderManager(provider))
				.authorizeHttpRequests(requests -> requests
						.requestMatchers(HttpMethod.GET, CURRENT_USER_PATH, CURRENT_MEMBERSHIP_PATH)
						.authenticated()
						.anyRequest().denyAll())
				.sessionManagement(session -> session
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.httpBasic(Customizer.withDefaults())
				.build();
	}
}