/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 18, 2026
 */
package com.stellarsolutions.erp.security;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.stellarsolutions.erp.company.CompanyAccessService;
import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.company.CompanyMembershipController;
import com.stellarsolutions.erp.company.CompanyMembershipRepository;
import com.stellarsolutions.erp.company.CompanyMembershipService;
import com.stellarsolutions.erp.company.CompanyRepository;
import com.stellarsolutions.erp.inventory.StockMovementHistoryController;
import com.stellarsolutions.erp.inventory.StockMovementHistoryService;
import com.stellarsolutions.erp.inventory.StockOverviewController;
import com.stellarsolutions.erp.inventory.StockOverviewService;
import com.stellarsolutions.erp.user.AppUser;
import com.stellarsolutions.erp.user.AppUserRepository;

@WebMvcTest(controllers = {
		StockOverviewController.class,
		StockMovementHistoryController.class,
		CompanyMembershipController.class
}, properties = "server.address=127.0.0.1")
@ActiveProfiles("inventory-local")
@Import({
		LocalAuthenticationConfig.class,
		PasswordEncoderConfig.class,
		AppUserDetailsService.class,
		CompanyAccessService.class,
		CompanyMembershipService.class
})
class InventoryAccessMvcTest {

	private static final long USER_ID = 42L;
	private static final String EMAIL = "inventory-mvc@example.test";
	private static final String TEST_PASSWORD = "local-inventory-mvc-test";
	private static final String BASIC_AUTH = "Basic "
			+ HttpHeaders.encodeBasicAuth(EMAIL, TEST_PASSWORD, StandardCharsets.UTF_8);

	private static final String STOCK_BALANCES = "/api/companies/1/stock-balances";
	private static final String STOCK_MOVEMENTS = "/api/companies/1/articles/1/stock-movements";
	private static final String MEMBERSHIPS = "/api/companies/1/memberships";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private AppUserRepository appUserRepository;

	@MockitoBean
	private CompanyMembershipRepository membershipRepository;

	@MockitoBean
	private CompanyRepository companyRepository;

	@MockitoBean
	private StockOverviewService stockOverviewService;

	@MockitoBean
	private StockMovementHistoryService historyService;

	@BeforeEach
	void setUpAccount() {
		AppUser user = new AppUser(EMAIL, passwordEncoder.encode(TEST_PASSWORD), "Probni", "Korisnik");
		ReflectionTestUtils.setField(user, "id", USER_ID);
		when(appUserRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
	}

	@ParameterizedTest
	@ValueSource(strings = { STOCK_BALANCES, STOCK_MOVEMENTS, MEMBERSHIPS })
	void rejectsGetAndHeadWithoutAuthentication(String path) throws Exception {
		mvc.perform(get(path)).andExpect(status().isUnauthorized());
		mvc.perform(head(path)).andExpect(status().isUnauthorized());
		verifyNoInteractions(membershipRepository, stockOverviewService, historyService);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"/api/companies/2/stock-balances",
			"/api/companies/2/articles/1/stock-movements",
			"/api/companies/2/memberships"
	})
	void rejectsAccessToAnotherCompany(String path) throws Exception {
		when(membershipRepository.findActiveRole(1L, USER_ID)).thenReturn(Optional.of(Role.OWNER));
		when(membershipRepository.findActiveRole(2L, USER_ID)).thenReturn(Optional.empty());

		mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, BASIC_AUTH))
				.andExpect(status().isForbidden());

		verify(membershipRepository).findActiveRole(2L, USER_ID);
		verify(membershipRepository, never()).findAllByCompany_IdOrderByIdAsc(2L);
		verifyNoInteractions(stockOverviewService, historyService);
	}

	@ParameterizedTest
	@EnumSource(Role.class)
	void allowsStockReadsForEveryActiveRole(Role role) throws Exception {
		when(membershipRepository.findActiveRole(1L, USER_ID)).thenReturn(Optional.of(role));
		var page = PageRequest.of(0, 20);
		when(stockOverviewService.getOverview(1L, 0, 20))
				.thenReturn(new SliceImpl<>(List.of(), page, false));
		when(historyService.getHistory(1L, 1L, 0, 20))
				.thenReturn(new SliceImpl<>(List.of(), page, false));

		mvc.perform(get(STOCK_BALANCES).header(HttpHeaders.AUTHORIZATION, BASIC_AUTH))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray());
		mvc.perform(get(STOCK_MOVEMENTS).header(HttpHeaders.AUTHORIZATION, BASIC_AUTH))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray());
	}

	@ParameterizedTest
	@EnumSource(value = Role.class, names = { "ADMIN", "ACCOUNTANT", "EMPLOYEE" })
	void rejectsMembershipListingForNonOwners(Role role) throws Exception {
		when(membershipRepository.findActiveRole(1L, USER_ID)).thenReturn(Optional.of(role));

		mvc.perform(get(MEMBERSHIPS).header(HttpHeaders.AUTHORIZATION, BASIC_AUTH))
				.andExpect(status().isForbidden());

		verify(membershipRepository, never()).findAllByCompany_IdOrderByIdAsc(1L);
	}

	@Test
	void allowsOwnerToListMemberships() throws Exception {
		when(membershipRepository.findActiveRole(1L, USER_ID)).thenReturn(Optional.of(Role.OWNER));
		when(membershipRepository.findAllByCompany_IdOrderByIdAsc(1L)).thenReturn(List.of());

		mvc.perform(get(MEMBERSHIPS).header(HttpHeaders.AUTHORIZATION, BASIC_AUTH))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray());
	}
}