package note_api.user;

public record AccountResponse(
        String userId,
        String mailAddress,
        String authProvider
) {}
