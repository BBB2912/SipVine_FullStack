package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for POST /api/posts/{postId}/comments
 *
 * accountId intentionally removed — set from JWT in CommentController.
 */
@Schema(description = "Add comment — accountId is taken from your JWT token automatically")
public class CreateCommentDTO {

    // accountId is NOT exposed to client — injected from JWT in controller
    @Schema(hidden = true)
    private UUID accountId;

    @Schema(description = "Parent comment ID for replies — leave null for root comment")
    private UUID parentId;

    @NotBlank(message = "Content is required.")
    @Schema(description = "Comment text")
    private String content;

    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public UUID getParentId() { return parentId; }
    public void setParentId(UUID parentId) { this.parentId = parentId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
