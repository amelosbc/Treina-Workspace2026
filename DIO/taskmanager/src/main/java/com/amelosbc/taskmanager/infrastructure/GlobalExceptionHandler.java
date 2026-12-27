package com.amelosbc.taskmanager.infrastructure;

import com.amelosbc.taskmanager.domain.BoardNotEmptyException;
import com.amelosbc.taskmanager.domain.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Global exception handler for the Task Manager API.
 *
 * <p>Catches specific exceptions thrown across all controllers and
 * returns standardized error responses.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles {@link ResourceNotFoundException} and returns a 404 response.
     *
     * @param ex the exception
     * @return a 404 response with error details
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFoundException(ResourceNotFoundException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", "Not Found");
        body.put("message", ex.getMessage());

        return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
    }

    /**
     * Handles {@link BoardNotEmptyException} and returns a 409 Conflict response
     * with structured metadata for frontend cascade confirmation.
     *
     * @param ex the exception
     * @return a 409 response with active task count details
     */
    @ExceptionHandler(BoardNotEmptyException.class)
    public ResponseEntity<Map<String, Object>> handleBoardNotEmptyException(BoardNotEmptyException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.CONFLICT.value());
        body.put("error", "Conflict");
        body.put("code", "BOARD_HAS_ACTIVE_TASKS");
        body.put("activeTaskCount", ex.getActiveTaskCount());
        body.put("message", ex.getMessage());

        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }

    /**
     * Handles bean validation errors and returns a 400 response with field-level details.
     *
     * @param ex the validation exception
     * @return a 400 response with validation error details
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "Bad Request");

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.put(error.getField(), error.getDefaultMessage())
        );
        body.put("fieldErrors", fieldErrors);

        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles malformed JSON payloads and invalid enum values with a 400 response.
     * The message is fixed, so no parser or class detail is exposed.
     *
     * @param ex the exception
     * @return a 400 response with error details
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return errorResponse(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido ou malformado.");
    }

    /**
     * Handles a URL or query parameter with the wrong type with a 400 response.
     * Only the parameter name, which comes from the route definition, is reported.
     *
     * @param ex the exception
     * @return a 400 response with error details
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return errorResponse(HttpStatus.BAD_REQUEST, "Valor inválido para o parâmetro '" + ex.getName() + "'.");
    }

    /**
     * Handles a request whose HTTP method is not supported by an existing route with a 405 response.
     * The message is fixed, so no internal detail is exposed.
     *
     * @param ex the exception
     * @return a 405 response with error details
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return errorResponse(HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP não suportado para esta rota.");
    }

    /**
     * Handles a request body with an unsupported Content-Type with a 415 response.
     *
     * @param ex the exception
     * @return a 415 response with error details
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return errorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de conteúdo não suportado. Use application/json.");
    }

    /**
     * Handles a request to a route that does not exist with a 404 response.
     *
     * @param ex the exception
     * @return a 404 response with error details
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResourceFound(NoResourceFoundException ex) {
        return errorResponse(HttpStatus.NOT_FOUND, "Recurso não encontrado.");
    }

    /**
     * Builds the standard error body: timestamp, status, error and a fixed message.
     */
    private static ResponseEntity<Map<String, Object>> errorResponse(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);

        return new ResponseEntity<>(body, status);
    }

    /**
     * Handles all other unhandled exceptions and returns a 500 response.
     *
     * @param ex the exception
     * @return a 500 response with error details
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        // O detalhe fica só no log do servidor; o cliente recebe uma mensagem fixa.
        LOGGER.error("Falha inesperada ao processar a requisição", ex);

        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno do servidor.");
    }
}
