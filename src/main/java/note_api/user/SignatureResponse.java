package note_api.user;

/** 계정 서명 한 건. active면 새 메일과 답장에 사용. */
public record SignatureResponse(
        Long signatureSeq,
        String name,
        String body,
        boolean active
) {}
