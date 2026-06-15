package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateTicketAttachmentDTO;
import com.gsips.gsips_api.entity.Ticket;
import com.gsips.gsips_api.entity.TicketAttachment;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.TicketAttachmentRepository;
import com.gsips.gsips_api.repository.TicketRepository;
import com.gsips.gsips_api.service.impl.TicketAttachmentServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TicketAttachmentService — File Attachments")
class TicketAttachmentServiceTest {

    @Mock TicketAttachmentRepository attachmentRepo;
    @Mock TicketRepository ticketRepo;
    @InjectMocks TicketAttachmentServiceImpl attachmentService;

    private UUID ticketId, attachmentId, uploaderId;
    private Ticket ticket;
    private TicketAttachment attachment;

    @BeforeEach
    void setUp() {
        ticketId     = UUID.randomUUID();
        attachmentId = UUID.randomUUID();
        uploaderId   = UUID.randomUUID();

        ticket = new Ticket();
        ticket.setId(ticketId);

        attachment = new TicketAttachment();
        attachment.setId(attachmentId);
        attachment.setTicketId(ticketId);
        attachment.setUploaderId(uploaderId);
        attachment.setFileName("screenshot.png");
        attachment.setFileUrl("https://cdn.gsips.com/screenshot.png");
        attachment.setMimeType("image/png");
    }

    // ── UPLOAD ────────────────────────────────────────────────────────────────
    @Test @DisplayName("upload — success when ticket exists")
    void upload_success() {
        CreateTicketAttachmentDTO dto = new CreateTicketAttachmentDTO();
        dto.setUploaderId(uploaderId);
        dto.setFileName("screenshot.png");
        dto.setFileUrl("https://cdn.gsips.com/screenshot.png");
        dto.setMimeType("image/png");
        dto.setFileSizeBytes(204800L);

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(attachmentRepo.save(any())).thenReturn(attachment);

        TicketAttachment result = attachmentService.upload(ticketId, dto);

        assertThat(result.getFileName()).isEqualTo("screenshot.png");
        assertThat(result.getFileUrl()).isEqualTo("https://cdn.gsips.com/screenshot.png");
        assertThat(result.getMimeType()).isEqualTo("image/png");
        verify(attachmentRepo).save(any());
    }

    @Test @DisplayName("upload — throws ResourceNotFoundException when ticket missing")
    void upload_ticketNotFound() {
        CreateTicketAttachmentDTO dto = new CreateTicketAttachmentDTO();
        dto.setUploaderId(uploaderId);
        dto.setFileName("file.pdf");
        dto.setFileUrl("https://cdn.gsips.com/file.pdf");

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> attachmentService.upload(ticketId, dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("upload — message attachment includes messageId")
    void upload_withMessageId() {
        CreateTicketAttachmentDTO dto = new CreateTicketAttachmentDTO();
        dto.setUploaderId(uploaderId);
        dto.setFileName("receipt.pdf");
        dto.setFileUrl("https://cdn.gsips.com/receipt.pdf");
        dto.setMessageId(99L);

        TicketAttachment withMessage = new TicketAttachment();
        withMessage.setId(UUID.randomUUID());
        withMessage.setTicketId(ticketId);
        withMessage.setMessageId(99L);
        withMessage.setFileName("receipt.pdf");

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(attachmentRepo.save(any())).thenReturn(withMessage);

        TicketAttachment result = attachmentService.upload(ticketId, dto);
        assertThat(result.getMessageId()).isEqualTo(99L);
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────
    @Test @DisplayName("getById — returns attachment when found")
    void getById_found() {
        when(attachmentRepo.findById(attachmentId)).thenReturn(Optional.of(attachment));
        assertThat(attachmentService.getById(attachmentId).getFileName())
                .isEqualTo("screenshot.png");
    }

    @Test @DisplayName("getById — throws ResourceNotFoundException when missing")
    void getById_notFound() {
        when(attachmentRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> attachmentService.getById(UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET BY TICKET ─────────────────────────────────────────────────────────
    @Test @DisplayName("getByTicket — returns attachments for ticket")
    void getByTicket_returnsList() {
        when(attachmentRepo.findByTicketIdOrderByCreatedAtAsc(ticketId))
                .thenReturn(List.of(attachment));
        assertThat(attachmentService.getByTicket(ticketId)).hasSize(1);
    }

    // ── GET BY MESSAGE ────────────────────────────────────────────────────────
    @Test @DisplayName("getByMessage — returns attachments for message")
    void getByMessage_returnsList() {
        when(attachmentRepo.findByMessageIdOrderByCreatedAtAsc(99L))
                .thenReturn(List.of(attachment));
        assertThat(attachmentService.getByMessage(99L)).hasSize(1);
    }

    // ── DELETE ────────────────────────────────────────────────────────────────
    @Test @DisplayName("delete — removes attachment after existence check")
    void delete_success() {
        when(attachmentRepo.findById(attachmentId)).thenReturn(Optional.of(attachment));
        doNothing().when(attachmentRepo).deleteById(attachmentId);

        attachmentService.delete(attachmentId);

        verify(attachmentRepo).deleteById(attachmentId);
    }

    @Test @DisplayName("delete — throws ResourceNotFoundException when attachment missing")
    void delete_notFound() {
        when(attachmentRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> attachmentService.delete(UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
