package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for POST /api/tickets/{ticketId}/attachments
 *
 * uploaderId is NOT in the Swagger form —
 * it is set from JWT in TicketAttachmentController.
 */
@Schema(description = "Upload attachment to a ticket — uploaderId set from JWT automatically")
public class CreateTicketAttachmentDTO {

    @Schema(hidden = true)
    private UUID uploaderId;

    private Long messageId;

    @NotBlank(message = "File name is required.")
    @Schema(description = "Original file name e.g. screenshot.png")
    private String fileName;

    @NotBlank(message = "File URL is required.")
    @Schema(description = "File URL — S3 or CDN link")
    private String fileUrl;

    @Schema(description = "File size in bytes")
    private Long fileSizeBytes;

    @Schema(description = "MIME type e.g. image/png, application/pdf")
    private String mimeType;

    public UUID getUploaderId() { return uploaderId; }
    public void setUploaderId(UUID uploaderId) { this.uploaderId = uploaderId; }
    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
	public Integer getFileSize() {
		// TODO Auto-generated method stub
		return null;
	}
}
