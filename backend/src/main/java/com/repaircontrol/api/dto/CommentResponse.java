package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record CommentResponse(
        Long id,
        @JsonProperty("work_card_id") Long workCardId,
        @JsonProperty("author_id") Long authorId,
        @JsonProperty("author_name") String authorName,
        String content,
        @JsonProperty("created_at") Instant createdAt
) {
}
