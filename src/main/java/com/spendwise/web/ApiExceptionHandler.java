package com.spendwise.web;

import com.spendwise.service.EntryValidationException;
import com.spendwise.service.DomainConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleBeanValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return badRequest("Please correct the highlighted fields.", errors);
    }

    @ExceptionHandler(EntryValidationException.class)
    public ResponseEntity<Map<String, Object>> handleEntryValidation(EntryValidationException exception) {
        return badRequest("Please correct the highlighted fields.",
                Map.of(exception.getField(), exception.getMessage()));
    }

    @ExceptionHandler(DomainConflictException.class)
    public ResponseEntity<Map<String, Object>> handleDomainConflict(DomainConflictException exception) {
        return conflict(exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataConflict() {
        return conflict("This item cannot be changed because it is still in use or duplicates an existing value.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableRequest() {
        return badRequest("The submitted entry could not be read.",
                Map.of("_form", "Check the values and try again."));
    }

    private ResponseEntity<Map<String, Object>> badRequest(String message, Map<String, String> errors) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", message);
        response.put("errors", errors);
        return ResponseEntity.badRequest().body(response);
    }

    private ResponseEntity<Map<String, Object>> conflict(String message) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", message, "errors", Map.of("_form", message)));
    }
}