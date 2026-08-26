package com.repaircontrol.repo;

import com.repaircontrol.domain.WorkSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkSubmissionRepository extends JpaRepository<WorkSubmission, Long> {
    List<WorkSubmission> findByWorkCardIdOrderBySubmittedAtAsc(Long workCardId);
}
