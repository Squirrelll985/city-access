package com.campus.canteen.config;

import com.campus.canteen.common.ApiException;
import com.campus.canteen.common.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApi(ApiException e) {
        HttpStatus st = HttpStatus.resolve(e.getStatus());
        if (st == null) {
            st = HttpStatus.BAD_REQUEST;
        }
        return ResponseEntity.status(st).body(ApiResponse.fail(e.getStatus(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(f -> f.getDefaultMessage())
                .orElse("参数错误");
        return ResponseEntity.badRequest().body(ApiResponse.fail(400, msg));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception e) {
        log.error("未处理异常", e);
        String msg = resolveMessage(e);
        if (msg.length() > 220) {
            msg = msg.substring(0, 220) + "...";
        }
        return ResponseEntity.internalServerError().body(ApiResponse.fail(500, msg));
    }

    private static String resolveMessage(Exception e) {
        Throwable t = e;
        for (int i = 0; i < 5 && t != null; i++) {
            String m = t.getMessage();
            if (m != null && !m.isBlank()) {
                return m;
            }
            if (t.getCause() != null && t.getCause() != t) {
                t = t.getCause();
            } else {
                break;
            }
        }
        return "服务器异常（控制台有详细日志）";
    }
}
