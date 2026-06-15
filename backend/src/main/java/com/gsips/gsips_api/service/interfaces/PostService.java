package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Post;
import java.util.List;
import java.util.UUID;

public interface PostService {
    Post create(CreatePostDTO dto);
    Post update(UUID id, UpdatePostDTO dto);
    Post getById(UUID id);
    List<Post> getAll();                                  // ← added for admin/moderator
    List<Post> getAllActive();
    List<Post> getByAccount(UUID accountId);
    List<Post> getByStatus(String status);
    Post updateStatus(UUID id, UpdatePostStatusDTO dto);
    Post like(UUID id);
    Post unlike(UUID id);
    Post share(UUID id);
    void delete(UUID id);
}
