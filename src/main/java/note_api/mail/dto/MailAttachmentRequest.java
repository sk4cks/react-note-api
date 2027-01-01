package note_api.mail.dto;

import jakarta.validation.constraints.NotBlank;

public record MailAttachmentRequest(
        @NotBlank(message = "MAIL_ATTACHMENT_FILENAME") String filename,
        String contentType,
        @NotBlank(message = "MAIL_ATTACHMENT_EMPTY") String contentBase64) {}
