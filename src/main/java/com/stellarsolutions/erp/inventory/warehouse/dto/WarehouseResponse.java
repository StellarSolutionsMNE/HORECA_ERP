/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 23, 2026
 */
package com.stellarsolutions.erp.inventory.warehouse.dto;

import com.stellarsolutions.erp.inventory.warehouse.Warehouse;

public record WarehouseResponse(
		Long id,
		Long companyId,
		String code,
		String name,
		boolean active
) {

	public static WarehouseResponse from(
			Warehouse warehouse) {

		return new WarehouseResponse(
				warehouse.getId(),
				warehouse.getCompany().getId(),
				warehouse.getCode(),
				warehouse.getName(),
				warehouse.isActive());
	}
}