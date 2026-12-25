package note_api.user;

/** 서명 저장 항목. signatureSeq가 없으면 새 서명. */
public record SignatureSaveRequest(
        Long signatureSeq,
        String name,
        String body,
        boolean active
) {}
