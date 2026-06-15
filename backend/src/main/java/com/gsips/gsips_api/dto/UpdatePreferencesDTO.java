package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/accounts/{id}/preferences
 * Maps to AccountService.updatePreferences(...)
 */
public class UpdatePreferencesDTO {

    @NotBlank(message = "Theme is required.")
    @Pattern(regexp = "light|dark|system",
             message = "Theme must be one of: light, dark, system.")
    private String prefTheme;

    private boolean prefCompactView;

    @NotBlank(message = "Date format is required.")
    @Pattern(regexp = "DD/MM/YYYY|MM/DD/YYYY|YYYY-MM-DD",
             message = "Date format must be one of: DD/MM/YYYY, MM/DD/YYYY, YYYY-MM-DD.")
    private String prefDateFormat;

    public String getPrefTheme() { return prefTheme; }
    public void setPrefTheme(String prefTheme) { this.prefTheme = prefTheme; }
    public boolean isPrefCompactView() { return prefCompactView; }
    public void setPrefCompactView(boolean prefCompactView) { this.prefCompactView = prefCompactView; }
    public String getPrefDateFormat() { return prefDateFormat; }
    public void setPrefDateFormat(String prefDateFormat) { this.prefDateFormat = prefDateFormat; }
}
