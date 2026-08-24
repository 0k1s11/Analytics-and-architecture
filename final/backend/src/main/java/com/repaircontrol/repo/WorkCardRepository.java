package com.repaircontrol.repo;

import com.repaircontrol.domain.WorkCard;
import com.repaircontrol.domain.WorkCardStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface WorkCardRepository extends JpaRepository<WorkCard, Long> {
    List<WorkCard> findByObjectIdOrderByCreatedAtDesc(Long objectId);

    @Query("select coalesce(sum(w.price), 0) from WorkCard w where w.object.id = :objectId")
    BigDecimal sumPriceByObjectId(@Param("objectId") Long objectId);

    @Query("select coalesce(sum(w.price), 0) from WorkCard w where w.object.id = :objectId and w.status = :status")
    BigDecimal sumPriceByObjectIdAndStatus(@Param("objectId") Long objectId, @Param("status") WorkCardStatus status);
}
