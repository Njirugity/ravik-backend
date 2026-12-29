package net.ravik_cms.ravik_backend.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.LocalDate;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrors> resourceNotFoundException(ResourceNotFoundException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrors> handleValidationException(MethodArgumentNotValidException e){
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        if (message.isBlank()) {
            message = "Validation failed";
        }
        ApiErrors errors = new ApiErrors(message, HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ApiErrors> userAlreadyExistException(UserAlreadyExistsException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrors> accessDeniedException(AccessDeniedException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.FORBIDDEN.value(), LocalDate.now());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errors);
    }
    @ExceptionHandler(CircularDependencyException.class)
    public ResponseEntity<ApiErrors> circularDependencyException(CircularDependencyException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.CONFLICT.value(), LocalDate.now());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errors);
    }
    @ExceptionHandler(InvalidDependencyException.class)
    public ResponseEntity<ApiErrors> invalidDependencyException(InvalidDependencyException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(UnsupportedPaymentCategoryException.class)
    public ResponseEntity<ApiErrors> unsupportedPaymentCategoryException(UnsupportedPaymentCategoryException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(FieldRequiredException.class)
    public ResponseEntity<ApiErrors> fieldRequiredException(FieldRequiredException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiErrors> invalidTokenException(InvalidTokenException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.UNAUTHORIZED.value(), LocalDate.now());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errors);
    }
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrors> invalidCredentialsException(InvalidCredentialsException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.UNAUTHORIZED.value(), LocalDate.now());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errors);
    }
    @ExceptionHandler(EmailNotVerifiedException.class)
    public ResponseEntity<ApiErrors> emailNotVerifiedException(EmailNotVerifiedException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.FORBIDDEN.value(), LocalDate.now());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errors);
    }
    @ExceptionHandler(EmptyResourceException.class)
    public ResponseEntity<ApiErrors> emptyResourceException(EmptyResourceException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(InvalidFileStructureException.class)
    public ResponseEntity<ApiErrors> invalidFileStructureException(InvalidFileStructureException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrors> handleFileSizeError(MaxUploadSizeExceededException e){
        ApiErrors errors =  new ApiErrors("Error: One or more files exceed the maximum allowed size limit.",
                HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(InvalidOtpException.class)
    public ResponseEntity<ApiErrors> invalidOtpException(InvalidOtpException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(WeakPasswordException.class)
    public ResponseEntity<ApiErrors> weakPasswordException(WeakPasswordException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(IncorrectPasswordException.class)
    public ResponseEntity<ApiErrors> incorrectPasswordException(IncorrectPasswordException e){
        ApiErrors errors = new ApiErrors(e.getMessage(), HttpStatus.BAD_REQUEST.value(), LocalDate.now());
        return ResponseEntity.badRequest().body(errors);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrors> unexpectedException(Exception e){
        // Spring's own exceptions (unknown route, unreadable body, wrong method) carry their status.
        if (e instanceof ErrorResponse errorResponse) {
            int status = errorResponse.getStatusCode().value();
            return ResponseEntity.status(status).body(new ApiErrors(e.getMessage(), status, LocalDate.now()));
        }
        log.error("Unhandled exception", e);
        ApiErrors errors = new ApiErrors("An unexpected error occurred", HttpStatus.INTERNAL_SERVER_ERROR.value(), LocalDate.now());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errors);
    }
}
