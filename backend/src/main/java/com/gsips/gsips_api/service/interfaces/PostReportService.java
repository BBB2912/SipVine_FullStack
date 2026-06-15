package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.PostReport;
import java.util.List;
import java.util.UUID;

public interface PostReportService {
    PostReport report(UUID postId, CreatePostReportDTO dto);
    PostReport getById(UUID id);
    List<PostReport> getByPost(UUID postId);
    List<PostReport> getAll();
    List<PostReport> getByStatus(String status);
    PostReport review(UUID id, ReviewPostReportDTO dto);
}
