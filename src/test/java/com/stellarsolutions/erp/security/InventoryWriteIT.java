/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 22, 2026
 */
package com.stellarsolutions.erp.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.stellarsolutions.erp.company.Company;
import com.stellarsolutions.erp.company.CompanyMembership;
import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.company.CompanyMembershipRepository;
import com.stellarsolutions.erp.company.CompanyRepository;
import com.stellarsolutions.erp.inventory.StockMovement;
import com.stellarsolutions.erp.inventory.StockMovementRepository;
import com.stellarsolutions.erp.inventory.article.Article;
import com.stellarsolutions.erp.inventory.article.ArticleRepository;
import com.stellarsolutions.erp.user.AppUser;
import com.stellarsolutions.erp.user.AppUserRepository;

import jakarta.servlet.http.Cookie;

@SpringBootTest(properties = {
		"server.address=127.0.0.1",
		"spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/stellar_erp_test",
		"spring.flyway.url=${spring.datasource.url}"
})
@AutoConfigureMockMvc
@ActiveProfiles("inventory-local")
@Transactional
class InventoryWriteIT {

	private static final String NEW_ARTICLE = """
			{"code":"TEST-02","name":"Sok","unitOfMeasure":"kom"}
			""";

	private static final String ACTIVE_ADMIN = """
			{"role":"ADMIN","active":true}
			""";

	@Autowired
	MockMvc mvc;

	@Autowired
	PasswordEncoder encoder;

	@Autowired
	CompanyRepository companies;

	@Autowired
	AppUserRepository users;

	@Autowired
	CompanyMembershipRepository memberships;

	@Autowired
	ArticleRepository articles;

	@Autowired
	StockMovementRepository movements;

	private Company company;
	private AppUser actor;
	private Article article;

	private String base;
	private String auth;
	private Cookie csrf;

	@BeforeEach
	void setUp() throws Exception {

		company = companies.save(
				new Company(
						"Test ERP",
						UUID.randomUUID().toString(),
						"ME"));

		article = articles.save(
				new Article(
						company,
						"TEST-01",
						"Voda",
						"kom"));

		base = "/api/companies/" + company.getId();

		String password = UUID.randomUUID().toString();

		actor = newUser(password);

		auth = "Basic " + HttpHeaders.encodeBasicAuth(
				actor.getEmail(),
				password,
				StandardCharsets.UTF_8);

		csrf = mvc.perform(get("/api/auth/me")
				.header(AUTHORIZATION, auth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(actor.getId()))
				.andExpect(cookie().exists("XSRF-TOKEN"))
				.andReturn()
				.getResponse()
				.getCookie("XSRF-TOKEN");
	}

	private AppUser newUser(String password) {

		return users.save(new AppUser(
				UUID.randomUUID() + "@example.test",
				encoder.encode(password),
				"Test",
				"Korisnik"));
	}

	private CompanyMembership joinAs(Role role) {

		return memberships.save(
				new CompanyMembership(company, actor, role));
	}

	private MockHttpServletRequestBuilder json(
			HttpMethod method,
			String path,
			String body) {

		return request(method, base + path)
				.contentType(APPLICATION_JSON)
				.content(body);
	}

	private ResultActions send(
			HttpMethod method,
			String path,
			String body) throws Exception {

		return mvc.perform(json(method, path, body)
				.header(AUTHORIZATION, auth)
				.cookie(csrf)
				.header("X-XSRF-TOKEN", csrf.getValue()));
	}

	private String quantity(int amount) {

		return """
				{
				    "articleId": %d,
				    "quantity": %d
				}
				""".formatted(article.getId(), amount);
	}

	private String adjustment(int delta) {

		return """
				{
				    "articleId": %d,
				    "quantityDelta": %d,
				    "reason": "Popis"
				}
				""".formatted(article.getId(), delta);
	}

	private void assertStock(int expected) {

		assertThat(movements.sumQuantityByCompanyAndArticle(
				company.getId(),
				article.getId()))
				.isEqualByComparingTo(BigDecimal.valueOf(expected));
	}

	private String addMember(AppUser user) {

		return """
				{
				    "email": "%s",
				    "role": "EMPLOYEE"
				}
				""".formatted(user.getEmail());
	}

	// Korak 58 - Autentifikacija i CSRF

	@Test
	void requiresAuthenticationAndCsrfOnAllWrites() throws Exception {

		var owner = joinAs(Role.OWNER);
		var candidate = newUser(UUID.randomUUID().toString());

		assertProtected(
				POST,
				"/articles",
				NEW_ARTICLE);

		assertProtected(
				POST,
				"/stock-receipts/" + UUID.randomUUID(),
				quantity(4));

		assertProtected(
				POST,
				"/stock-issues/" + UUID.randomUUID(),
				quantity(2));

		assertProtected(
				POST,
				"/stock-adjustments/" + UUID.randomUUID(),
				adjustment(1));

		assertProtected(
				POST,
				"/memberships",
				addMember(candidate));

		assertProtected(
				PUT,
				"/memberships/" + owner.getId(),
				ACTIVE_ADMIN);

		assertStock(0);
	}

	private void assertProtected(
			HttpMethod method,
			String path,
			String body) throws Exception {

		// Ispravan CSRF token, bez autentifikacije
		mvc.perform(json(method, path, body)
				.cookie(csrf)
				.header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isUnauthorized());

		// Autentifikovan korisnik bez CSRF tokena
		mvc.perform(json(method, path, body)
				.header(AUTHORIZATION, auth))
				.andExpect(status().isForbidden());

		// Cookie postoji, ali nedostaje zaglavlje
		mvc.perform(json(method, path, body)
				.header(AUTHORIZATION, auth)
				.cookie(csrf))
				.andExpect(status().isForbidden());

		// Pogrešan CSRF token
		mvc.perform(json(method, path, body)
				.header(AUTHORIZATION, auth)
				.cookie(csrf)
				.header("X-XSRF-TOKEN", "wrong-token"))
				.andExpect(status().isForbidden());
	}

	// Korak 59 - Provjera uloga i izolacije firmi

	@ParameterizedTest
	@CsvSource({
			"OWNER,      201, 200, 200, 13",
			"ADMIN,      201, 200, 200, 13",
			"EMPLOYEE,   403, 200, 403, 12",
			"ACCOUNTANT, 403, 403, 403, 10"
	})
	void checksInventoryRoles(
			Role role,
			int create,
			int move,
			int adjust,
			int balance) throws Exception {

		joinAs(role);

		movements.save(StockMovement.receipt(
				company.getId(),
				article.getId(),
				UUID.randomUUID(),
				BigDecimal.TEN));

		send(POST, "/articles", NEW_ARTICLE)
				.andExpect(status().is(create));

		send(POST,
				"/stock-receipts/" + UUID.randomUUID(),
				quantity(4))
				.andExpect(status().is(move));

		send(POST,
				"/stock-issues/" + UUID.randomUUID(),
				quantity(2))
				.andExpect(status().is(move));

		send(POST,
				"/stock-adjustments/" + UUID.randomUUID(),
				adjustment(1))
				.andExpect(status().is(adjust));

		assertThat(articles.existsByCompany_IdAndCode(
				company.getId(),
				"TEST-02"))
				.isEqualTo(create == 201);

		assertStock(balance);
	}

	@Test
	void ownerOfAnotherCompanyCannotWriteHere() throws Exception {

		var other = companies.save(new Company(
				"Druga firma",
				UUID.randomUUID().toString(),
				"ME"));

		memberships.save(
				new CompanyMembership(other, actor, Role.OWNER));

		var member = newUser(UUID.randomUUID().toString());

		var target = memberships.save(
				new CompanyMembership(company, member, Role.EMPLOYEE));

		send(POST, "/articles", NEW_ARTICLE)
				.andExpect(status().isForbidden());

		send(POST,
				"/stock-receipts/" + UUID.randomUUID(),
				quantity(4))
				.andExpect(status().isForbidden());

		send(POST,
				"/stock-issues/" + UUID.randomUUID(),
				quantity(2))
				.andExpect(status().isForbidden());

		send(POST,
				"/stock-adjustments/" + UUID.randomUUID(),
				adjustment(1))
				.andExpect(status().isForbidden());

		send(POST, "/memberships", addMember(actor))
				.andExpect(status().isForbidden());

		send(PUT, "/memberships/" + target.getId(), ACTIVE_ADMIN)
				.andExpect(status().isForbidden());

		assertStock(0);

		assertThat(articles.existsByCompany_IdAndCode(
				company.getId(), "TEST-02"))
				.isFalse();

		assertThat(memberships.findActiveRole(
				company.getId(), actor.getId()))
				.isEmpty();

		assertThat(memberships.findActiveRole(
				company.getId(), member.getId()))
				.contains(Role.EMPLOYEE);
	}

	@ParameterizedTest
	@EnumSource(value = Role.class, names = { "ADMIN", "EMPLOYEE", "ACCOUNTANT" })
	void rejectsMembershipChangesByNonOwners(
			Role role) throws Exception {

		var membership = joinAs(role);

		var other = newUser(UUID.randomUUID().toString());

		send(POST, "/memberships", addMember(other))
				.andExpect(status().isForbidden());

		send(PUT, "/memberships/" + membership.getId(), """
				{
				    "role": "OWNER",
				    "active": true
				}
				""")
				.andExpect(status().isForbidden());

		assertThat(memberships.existsByCompany_IdAndUser_Id(
				company.getId(),
				other.getId()))
				.isFalse();

		assertThat(memberships.findActiveRole(
				company.getId(),
				actor.getId()))
				.contains(role);
	}

	@Test
	void ownerManagesMembership() throws Exception {

		joinAs(Role.OWNER);

		var other = newUser(UUID.randomUUID().toString());

		String response = send(
				POST,
				"/memberships",
				addMember(other))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.userId").value(other.getId()))
				.andExpect(jsonPath("$.role").value("EMPLOYEE"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		Number id = JsonPath.read(response, "$.membershipId");

		String path = "/memberships/" + id;

		// Promjena uloge
		send(PUT, path, ACTIVE_ADMIN)
				.andExpect(status().isOk());

		assertThat(memberships.findActiveRole(
				company.getId(),
				other.getId()))
				.contains(Role.ADMIN);

		// Deaktivacija članstva
		send(PUT, path, """
				{
				    "role": "ADMIN",
				    "active": false
				}
				""")
				.andExpect(status().isOk());

		assertThat(memberships.findActiveRole(
				company.getId(),
				other.getId()))
				.isEmpty();

		// Ponovna aktivacija
		send(PUT, path, ACTIVE_ADMIN)
				.andExpect(status().isOk());

		assertThat(memberships.findActiveRole(
				company.getId(),
				other.getId()))
				.contains(Role.ADMIN);

		// Duplo članstvo
		send(POST, "/memberships", addMember(other))
				.andExpect(status().isConflict());
	}

	@ParameterizedTest
	@CsvSource({
			"OWNER, false",
			"ADMIN, true"
	})
	void keepsLastActiveOwner(
			Role role,
			boolean active) throws Exception {

		var owner = joinAs(Role.OWNER);

		send(PUT, "/memberships/" + owner.getId(), """
				{
				    "role": "%s",
				    "active": %s
				}
				""".formatted(role, active))
				.andExpect(status().isConflict());

		assertThat(memberships.findActiveRole(
				company.getId(),
				actor.getId()))
				.contains(Role.OWNER);
	}

	@Test
	void ownerCannotEditMembershipFromAnotherCompany()
			throws Exception {

		joinAs(Role.OWNER);

		var other = companies.save(new Company(
				"Druga firma",
				UUID.randomUUID().toString(),
				"ME"));

		var member = newUser(UUID.randomUUID().toString());

		var target = memberships.save(
				new CompanyMembership(other, member, Role.EMPLOYEE));

		send(PUT,
				"/memberships/" + target.getId(),
				ACTIVE_ADMIN)
				.andExpect(status().isNotFound());

		assertThat(memberships.findActiveRole(
				other.getId(),
				member.getId()))
				.contains(Role.EMPLOYEE);
	}

	// Korak 60 - Idempotentnost prijema robe

	@Test
	void rejectsReceiptUsingPositiveAdjustmentId()
			throws Exception {

		joinAs(Role.OWNER);

		UUID id = UUID.randomUUID();

		send(POST, "/stock-adjustments/" + id, adjustment(4))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.movementType")
						.value("ADJUSTMENT"));

		send(POST, "/stock-receipts/" + id, quantity(4))
				.andExpect(status().isConflict());

		var saved = movements.findByCompanyIdAndOperationId(
				company.getId(), id)
				.orElseThrow();

		assertThat(saved.getMovementType())
				.isEqualTo("ADJUSTMENT");

		assertStock(4);
	}

	@Test
	void replaysOnlyTheSameReceipt() throws Exception {

		joinAs(Role.EMPLOYEE);

		UUID id = UUID.randomUUID();

		String path = "/stock-receipts/" + id;

		send(POST, path, quantity(4))
				.andExpect(status().isOk());

		var saved = movements.findByCompanyIdAndOperationId(
				company.getId(), id)
				.orElseThrow();

		// Ponavljanje identičnog zahtjeva
		send(POST, path, quantity(4))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(saved.getId()));

		// Isti UUID sa drugačijom količinom
		send(POST, path, quantity(5))
				.andExpect(status().isConflict());

		assertStock(4);
	}
}