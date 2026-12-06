package note_api.common.constants;

/** DB DEL_YN. N 은 활성, Y 는 삭제. */
public final class DelYn {

    public static final String N = "N";
    public static final String Y = "Y";

    private DelYn() {
    }

    /** Y면 삭제. */
    public static boolean isDeleted(String delYn) {
        return Y.equals(delYn);
    }
}
