package com.lab.common;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

/** Spring rejects oversized uploads before any controller runs, so this must be global. */
@ControllerAdvice
public class UploadSizeExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ModelAndView uploadTooLarge() {
        return new ModelAndView(
                "error",
                Map.of("status", 413, "error", "Payload Too Large", "noJavaScript", true),
                HttpStatus.PAYLOAD_TOO_LARGE);
    }
}
