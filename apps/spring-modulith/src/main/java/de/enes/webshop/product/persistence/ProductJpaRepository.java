package de.enes.webshop.product.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data repository for products. Only used by {@link ProductPersistenceAdapter}.
 */
interface ProductJpaRepository extends JpaRepository<ProductEntity, Long> {

    @Query("""
            select p from ProductEntity p
            where lower(p.name) like lower(concat('%', :query, '%'))
               or lower(p.description) like lower(concat('%', :query, '%'))
            """)
    Page<ProductEntity> search(@Param("query") String query, Pageable pageable);
}
