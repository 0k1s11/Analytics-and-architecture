package com.repaircontrol.repo;

import com.repaircontrol.domain.ObjectMember;
import com.repaircontrol.domain.ObjectRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ObjectMemberRepository extends JpaRepository<ObjectMember, Long> {
    Optional<ObjectMember> findByObjectIdAndUserId(Long objectId, Long userId);

    boolean existsByObjectIdAndUserId(Long objectId, Long userId);

    List<ObjectMember> findByObjectIdOrderByCreatedAtAsc(Long objectId);

    Page<ObjectMember> findByUserId(Long userId, Pageable pageable);

    Page<ObjectMember> findByUserIdAndRole(Long userId, ObjectRole role, Pageable pageable);
}
