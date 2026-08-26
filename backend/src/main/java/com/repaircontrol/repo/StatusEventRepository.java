package com.repaircontrol.repo;

import com.repaircontrol.domain.StatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatusEventRepository extends JpaRepository<StatusEvent, Long> {
    List<StatusEvent> findByWorkCardIdOrderByCreatedAtAsc(Long workCardId);
}
