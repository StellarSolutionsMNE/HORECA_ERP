/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Nov 25, 2026
 */
package com.stellarsolutions.erp.inventory;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

	Optional<StockMovement> findByCompanyIdAndOperationId(
			Long companyId, UUID operationId);

	@Query("""
			select coalesce(sum(m.quantityDelta), 0)
			from StockMovement m
			where m.companyId = :companyId
			  and m.articleId = :articleId
			""")
	BigDecimal sumQuantityByCompanyAndArticle(
			@Param("companyId") long companyId,
			@Param("articleId") long articleId);
}
