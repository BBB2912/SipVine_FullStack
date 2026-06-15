package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Comment;
import java.util.List;
import java.util.UUID;

public interface CommentService {
    Comment addComment(UUID postId, CreateCommentDTO dto);
    Comment getById(UUID id);
    List<Comment> getByPost(UUID postId);
    List<Comment> getReplies(UUID parentId);
    Comment updateStatus(UUID id, UpdateCommentStatusDTO dto);
    void delete(UUID id);
}
