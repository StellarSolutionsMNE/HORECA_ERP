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

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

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

	@Transactional(propagation = Propagation.MANDATORY)
	@Query(value = """
			SELECT 1
			FROM pg_advisory_xact_lock(CAST(:articleId AS bigint))
			""", nativeQuery = true)
	Integer lockArticleForIssue(@Param("articleId") long articleId);

	Slice<StockMovement> findAllByCompanyIdAndArticleIdOrderByRecordedAtDescIdDesc(
			long companyId,
			long articleId,
			Pageable pageable);
}
