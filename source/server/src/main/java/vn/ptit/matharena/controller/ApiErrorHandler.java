package vn.ptit.matharena.controller;

import org.slf4j.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import vn.ptit.matharena.dto.*;

@RestControllerAdvice
public class ApiErrorHandler {
    private static final Logger log=LoggerFactory.getLogger(ApiErrorHandler.class);
    @ExceptionHandler(ApiException.class) public ResponseEntity<?> business(ApiException e){return ResponseEntity.status(e.status).body(Views.map("message",e.getMessage()));}
    @ExceptionHandler({MethodArgumentNotValidException.class,HttpMessageNotReadableException.class,MissingServletRequestPartException.class,MethodArgumentTypeMismatchException.class}) public ResponseEntity<?> validation(Exception e){return ResponseEntity.badRequest().body(Views.map("message","Dữ liệu nhập không hợp lệ hoặc thiếu trường bắt buộc."));}
    @ExceptionHandler(MaxUploadSizeExceededException.class) public ResponseEntity<?> uploadTooLarge(Exception e){return ResponseEntity.status(413).body(Views.map("message","Ảnh đại diện không được vượt quá 2 MB."));}
    @ExceptionHandler(DataIntegrityViolationException.class) public ResponseEntity<?> duplicate(Exception e){return ResponseEntity.status(409).body(Views.map("message","Dữ liệu bị trùng hoặc không đáp ứng ràng buộc. Vui lòng kiểm tra lại."));}
    @ExceptionHandler(Exception.class) public ResponseEntity<?> unexpected(Exception e){log.error("Request failed",e);return ResponseEntity.internalServerError().body(Views.map("message","Server chưa xử lý được yêu cầu. Vui lòng thử lại."));}
}
