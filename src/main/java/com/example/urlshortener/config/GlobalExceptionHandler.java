package com.example.urlshortener.config;

import com.example.urlshortener.service.ShortUrlService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<Object> error(HttpStatus status, String error, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", error);
        body.put("message", message);
        body.put("timestamp", DateTimeFormatter.ISO_INSTANT.format(Instant.now()));
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler({ShortUrlService.ShortNotFoundException.class})
    public ResponseEntity<Object> handleNotFound(ShortUrlService.ShortNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "short_not_found",
                "The short code '" + ex.getShortCode() + "' was not found.");
    }

    @ExceptionHandler({ShortUrlService.DuplicateAliasException.class})
    public ResponseEntity<Object> handleDuplicateAlias(ShortUrlService.DuplicateAliasException ex) {
        return error(HttpStatus.CONFLICT, "duplicate_alias",
                "The alias '" + ex.getAlias() + "' is already taken.");
    }

    @ExceptionHandler({DataIntegrityViolationException.class})
    public ResponseEntity<Object> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        return error(HttpStatus.CONFLICT, "duplicate_alias",
                "A URL with the supplied alias or short code already exists.");
    }

    @ExceptionHandler({IllegalArgumentException.class})
    public ResponseEntity<Object> handleIllegalArgument(IllegalArgumentException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "URL must start with http:// or https://";
        String code = "invalid_url".equals(message) || message.startsWith("URL must start with")
                ? "invalid_url" : "invalid_input";
        return error(HttpStatus.BAD_REQUEST, code, message);
    }

    @ExceptionHandler({NoResourceFoundException.class})
    public ResponseEntity<Object> handleNoResource(NoResourceFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "not_found", "Resource not found.");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class})
    public ResponseEntity<Object> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "invalid_input", "Malformed JSON request body.");
    }

    @ExceptionHandler({Exception.class})
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "An unexpected error occurred.");
    }
}
