package vn.ptit.matharena.dto;

public class ApiException extends RuntimeException {
    public final int status;
    public ApiException(int status, String message) { super(message); this.status = status; }
    public static ApiException bad(String message) { return new ApiException(400, message); }
    public static ApiException missing() { return new ApiException(404, "Không tìm thấy dữ liệu."); }
}
