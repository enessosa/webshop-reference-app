package de.enes.webshop.product.persistence;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data repository for stock. Only used by {@link ProductPersistenceAdapter}.
 */
interface StockJpaRepository extends JpaRepository<StockEntity, Long> {

    /** Locks the rows in a fixed order (by product id), so that concurrent reservations cannot deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StockEntity s where s.productId in :ids order by s.productId")
    List<StockEntity> lockAll(@Param("ids") Collection<Long> ids);
}
