/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.company;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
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

	@EntityGraph(attributePaths = "user")
	List<CompanyMembership> findAllByCompany_IdOrderByIdAsc(long companyId);

	Optional<CompanyMembership> findByIdAndCompany_Id(long membershipId, long companyId);

	boolean existsByCompany_IdAndUser_Id(long companyId, long userId);

	@Query("""
			select count(membership)
			from CompanyMembership membership
			join membership.user appUser
			where membership.company.id = :companyId
			  and membership.role = :role
			  and membership.active = true
			  and appUser.active = true
			""")
	long countActiveByCompanyAndRole(
			@Param("companyId") long companyId,
			@Param("role") CompanyMembership.Role role);
}