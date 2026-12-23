/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 23, 2026
 */
package com.stellarsolutions.erp.inventory.warehouse;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.company.Company;
import com.stellarsolutions.erp.company.CompanyAccessService;
import com.stellarsolutions.erp.company.CompanyMembership.Role;
import com.stellarsolutions.erp.company.CompanyRepository;
import com.stellarsolutions.erp.inventory.warehouse.dto.CreateWarehouseRequest;
import com.stellarsolutions.erp.inventory.warehouse.dto.WarehouseResponse;

@Service
public class WarehouseService {

	private final WarehouseRepository warehouses;
	private final CompanyRepository companies;
	private final CompanyAccessService access;

	public WarehouseService(
			WarehouseRepository warehouses,
			CompanyRepository companies,
			CompanyAccessService access) {

		this.warehouses = warehouses;
		this.companies = companies;
		this.access = access;
	}

	@Transactional(readOnly = true)
	public List<WarehouseResponse> list(
			long companyId,
			long userId) {

		access.requireActiveRole(companyId, userId);

		return warehouses.findAllByCompany_IdOrderByCodeAsc(companyId)
				.stream()
				.map(WarehouseResponse::from)
				.toList();
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public WarehouseResponse create(
			long companyId,
			long userId,
			CreateWarehouseRequest request) {

		requireManager(companyId, userId);

		Company company = companies.findByIdForUpdate(companyId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.FORBIDDEN));

		// Uloga se može promijeniti dok čekamo zaključavanje firme.
		requireManager(companyId, userId);

		if (warehouses.existsByCompany_IdAndCode(
				companyId,
				request.code())) {

			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Šifra skladišta već postoji u ovoj firmi.");
		}

		Warehouse warehouse = new Warehouse(
				company,
				request.code(),
				request.name());

		return WarehouseResponse.from(
				warehouses.save(warehouse));
	}

	private void requireManager(
			long companyId,
			long userId) {

		Role role = access.requireActiveRole(
				companyId,
				userId);

		if (role != Role.OWNER && role != Role.ADMIN) {

			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN,
					"Kreiranje skladišta zahtijeva ulogu OWNER ili ADMIN.");
		}
	}
}