/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.stellarsolutions.erp.company.Company;
import com.stellarsolutions.erp.company.CompanyMembership;
import com.stellarsolutions.erp.company.CompanyMembershipRepository;
import com.stellarsolutions.erp.company.CompanyRepository;

@Component
@Profile("inventory-local & inventory-seed")
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
public class LocalInventoryUserInitializer implements ApplicationRunner {

	private static final long COMPANY_ID = 1L;
	private static final String EMAIL = "inventory-demo@example.test";

	private final AppUserRepository appUserRepository;
	private final CompanyRepository companyRepository;
	private final CompanyMembershipRepository companyMembershipRepository;
	private final PasswordEncoder passwordEncoder;
	private final String password;

	public LocalInventoryUserInitializer(
			AppUserRepository appUserRepository,
			CompanyRepository companyRepository,
			CompanyMembershipRepository companyMembershipRepository,
			PasswordEncoder passwordEncoder,
			@Value("${stellar.local.user.password:}") String password) {
		this.appUserRepository = appUserRepository;
		this.companyRepository = companyRepository;
		this.companyMembershipRepository = companyMembershipRepository;
		this.passwordEncoder = passwordEncoder;
		this.password = password;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		var existing = appUserRepository.findByEmailIgnoreCase(EMAIL);
		if (existing.isPresent()) {
			companyMembershipRepository.findActiveRole(COMPANY_ID, existing.get().getId())
					.orElseThrow(() -> new IllegalStateException(
							"Probni nalog postoji. Potrebno je aktivno članstvo u firmi 1."));
			return;
		}

		if (password.isBlank()) {
			throw new IllegalStateException(
					"Postavi STELLAR_LOCAL_USER_PASSWORD za kreiranje probnog naloga.");
		}

		Company company = companyRepository.findById(COMPANY_ID)
				.filter(Company::isActive)
				.orElseThrow(() -> new IllegalStateException("Potrebna je aktivna firma sa ID-em 1."));

		AppUser user = appUserRepository.save(
				new AppUser(EMAIL, passwordEncoder.encode(password), "Probni", "Korisnik"));

		companyMembershipRepository.save(
				new CompanyMembership(company, user, CompanyMembership.Role.EMPLOYEE));
	}
}
