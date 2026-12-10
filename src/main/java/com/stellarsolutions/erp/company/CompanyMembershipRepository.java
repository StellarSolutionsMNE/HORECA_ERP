/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.company;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CompanyMembershipRepository
		extends JpaRepository<CompanyMembership, Long> {

	@Query("""
			select membership.role
			from CompanyMembership membership
			join membership.company company
			join membership.user appUser
			where company.id = :companyId
			  and appUser.id = :userId
			  and membership.active = true
			  and company.active = true
			  and appUser.active = true
			""")
	Optional<CompanyMembership.Role> findActiveRole(
			@Param("companyId") long companyId,
			@Param("userId") long userId);
}