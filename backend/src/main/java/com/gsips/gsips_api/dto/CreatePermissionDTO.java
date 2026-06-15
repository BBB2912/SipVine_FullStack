package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for POST /api/permissions  (super_admin only)
 * Maps to PermissionService.create(...)
 */
public class CreatePermissionDTO {

    @NotBlank(message = "Page key is required.")
    @Pattern(regexp = "^[a-z._]+$",
             message = "Page key must contain only lowercase letters, dots, and underscores (e.g. sip.manage).")
    private String pageKey;

    @NotBlank(message = "Label is required.")
    private String label;

    public String getPageKey() { return pageKey; }
    public void setPageKey(String pageKey) { this.pageKey = pageKey; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
}
