/**
 * @author Vladan Babić
 * @role Founder
 * @owner Stellar Solutions
 * @created Nov 24, 2026
 */
package com.stellarsolutions.erp.inventory.article;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArticleRepository extends JpaRepository<Article, Long> {

	@Query("""
			select article.id as articleId,
			       article.code as code,
			       article.name as name,
			       article.unitOfMeasure as unitOfMeasure,
			       article.active as active,
			       coalesce(sum(movement.quantityDelta), 0) as quantity
			from Article article
			left join StockMovement movement
			    on movement.companyId = article.company.id
			   and movement.articleId = article.id
			where article.company.id = :companyId
			group by article.id, article.code, article.name,
			         article.unitOfMeasure, article.active
			order by article.code asc
			""")
	Slice<StockOverviewRow> findStockOverview(
			@Param("companyId") long companyId, Pageable pageable);

	interface StockOverviewRow {
		Long getArticleId();

		String getCode();
		String getName();
		String getUnitOfMeasure();
		boolean isActive();
		BigDecimal getQuantity();
	}

	boolean existsByCompany_IdAndCode(Long companyId, String code);

	List<Article> findAllByCompany_IdOrderByCodeAsc(Long companyId);
}
