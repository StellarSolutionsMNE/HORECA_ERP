/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Dec 10, 2026
 */
package com.stellarsolutions.erp.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

	@Query("""
			select appUser
			from AppUser appUser
			where lower(appUser.email) = lower(:email)
			""")
	Optional<AppUser> findByEmailIgnoreCase(@Param("email") String email);
}