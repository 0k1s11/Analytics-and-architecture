package com.repaircontrol.repo;

import com.repaircontrol.domain.MediaAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaAttachmentRepository extends JpaRepository<MediaAttachment, Long> {
    List<MediaAttachment> findBySubmissionIdOrderByCreatedAtAsc(Long submissionId);
}
