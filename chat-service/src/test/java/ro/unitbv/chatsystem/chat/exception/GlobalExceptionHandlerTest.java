package ro.unitbv.chatsystem.chat.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import ro.unitbv.chatsystem.chat.dto.response.ErrorResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private static final String PATH = "/api/conversations";

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", PATH);
    }

    @Test
    void badRequestExceptionReturnsBadRequest() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBadRequest(new BadRequestException("Participants are required"), request);

        assertError(response, HttpStatus.BAD_REQUEST, "Participants are required");
    }

    @Test
    void forbiddenExceptionReturnsForbidden() {
        ResponseEntity<ErrorResponse> response =
                handler.handleForbidden(new ForbiddenException("User is not a participant"), request);

        assertError(response, HttpStatus.FORBIDDEN, "User is not a participant");
    }

    @Test
    void notFoundExceptionReturnsNotFound() {
        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(new NotFoundException("Conversation not found"), request);

        assertError(response, HttpStatus.NOT_FOUND, "Conversation not found");
    }

    @Test
    void validationErrorJoinsAllFieldMessages() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "type", "must not be null"));
        bindingResult.addError(new FieldError("request", "participantIds", "must not be null"));
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST, "type: must not be null; participantIds: must not be null");
    }

    @Test
    void invalidRequestReturnsGenericBadRequest() {
        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidRequest(mock(HttpMessageNotReadableException.class), request);

        assertError(response, HttpStatus.BAD_REQUEST, "Invalid request data");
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
