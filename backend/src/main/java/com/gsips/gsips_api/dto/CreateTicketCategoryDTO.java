package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for POST /api/ticket-categories  (admin only)
 */
public class CreateTicketCategoryDTO {

    @NotBlank(message = "Category name is required.")
    @Size(max = 100, message = "Category name must be 100 characters or less.")
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
