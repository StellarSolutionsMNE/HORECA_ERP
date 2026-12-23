/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 23, 2026
 */
package com.stellarsolutions.erp.inventory.warehouse.dto;

import java.util.Locale;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWarehouseRequest(

		@NotBlank @Size(max = 50) String code,

		@NotBlank @Size(max = 255) String name
) {

	public CreateWarehouseRequest {

		if (code != null) {
			code = code.strip().toUpperCase(Locale.ROOT);
		}

		if (name != null) {
			name = name.strip();
		}
	}
}