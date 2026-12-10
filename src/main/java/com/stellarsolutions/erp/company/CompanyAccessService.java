/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.company;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stellarsolutions.erp.company.CompanyMembership.Role;

@Service
public class CompanyAccessService {

	private final CompanyMembershipRepository companyMembershipRepository;

	public CompanyAccessService(CompanyMembershipRepository companyMembershipRepository) {
		this.companyMembershipRepository = companyMembershipRepository;
	}

	@Transactional(readOnly = true)
	public Role requireActiveRole(long companyId, long userId) {
		return companyMembershipRepository.findActiveRole(companyId, userId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.FORBIDDEN, "Nemate aktivno članstvo u ovoj firmi."));
	}
}