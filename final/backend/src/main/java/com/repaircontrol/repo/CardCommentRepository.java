package com.repaircontrol.repo;

import com.repaircontrol.domain.CardComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CardCommentRepository extends JpaRepository<CardComment, Long> {
    List<CardComment> findByWorkCardIdOrderByCreatedAtAsc(Long workCardId);
}
