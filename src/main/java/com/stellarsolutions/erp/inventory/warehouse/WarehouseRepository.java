/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 23, 2026
 */
package com.stellarsolutions.erp.inventory.warehouse;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseRepository
		extends JpaRepository<Warehouse, Long> {

	boolean existsByCompany_IdAndCode(
			long companyId,
			String code);

	List<Warehouse> findAllByCompany_IdOrderByCodeAsc(
			long companyId);
}