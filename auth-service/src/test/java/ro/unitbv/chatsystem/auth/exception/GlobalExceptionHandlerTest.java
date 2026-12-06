package ro.unitbv.chatsystem.auth.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import ro.unitbv.chatsystem.auth.exception.GlobalExceptionHandler.ErrorResponse;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private static final String PATH = "/api/auth/register";

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", PATH);
    }

    @Test
    void validationErrorReturnsBadRequestWithFieldMessage() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "must be a well-formed email address"));
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "email: must be a well-formed email address");
    }

    @Test
    void validationErrorWithoutFieldErrorsUsesDefaultMessage() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(new BeanPropertyBindingResult(new Object(), "request"));

        ResponseEntity<ErrorResponse> response = handler.handleValidation(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "Invalid request data");
    }

    @Test
    void unreadableBodyReturnsBadRequest() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidBody(request);

        assertError(response, HttpStatus.BAD_REQUEST, "Invalid JSON request body");
    }

    @Test
    void typeMismatchReturnsBadRequestWithParameterName() {
        MethodArgumentTypeMismatchException exception = mock(MethodArgumentTypeMismatchException.class);
        when(exception.getName()).thenReturn("X-User-Id");

        ResponseEntity<ErrorResponse> response = handler.handleInvalidArgument(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "Invalid value for X-User-Id");
    }

    @Test
    void responseStatusExceptionKeepsStatusAndReason() {
        ResponseStatusException exception =
                new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use");

        ResponseEntity<ErrorResponse> response = handler.handleStatus(exception, request);

        assertError(response, HttpStatus.CONFLICT, "Username is already in use");
    }

    @Test
    void uniqueConstraintViolationReturnsConflict() {
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "duplicate", new SQLException("duplicate key", "23505"));

        ResponseEntity<ErrorResponse> response = handler.handleDatabaseConstraint(exception, request);

        assertError(response, HttpStatus.CONFLICT, "Username or email is already in use");
    }

    @Test
    void otherDatabaseErrorReturnsInternalServerError() {
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "not null", new SQLException("null value", "23502"));

        ResponseEntity<ErrorResponse> response = handler.handleDatabaseConstraint(exception, request);

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "Could not persist user data");
    }

    private void assertError(ResponseEntity<ErrorResponse> response, HttpStatus status, String message) {
        ErrorResponse body = response.getBody();
        assertEquals(status, response.getStatusCode());
        assertNotNull(body);
        assertNotNull(body.timestamp());
        assertEquals(status.value(), body.status());
        assertEquals(status.getReasonPhrase(), body.error());
        assertEquals(message, body.message());
        assertEquals(PATH, body.path());
    }
}
