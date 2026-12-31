package com.shelfsense.exception;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler({
        BusinessRuleException.class,
        DataIntegrityViolationException.class,
        MethodArgumentNotValidException.class,
        MissingServletRequestParameterException.class,
        MethodArgumentTypeMismatchException.class,
        HttpMessageNotReadableException.class,
        java.time.format.DateTimeParseException.class,
        org.springframework.web.multipart.MaxUploadSizeExceededException.class
    })
    public Object invalid(Exception ex, HttpServletRequest req) {
        HttpStatus code =
                ex instanceof ResourceNotFoundException
                        ? HttpStatus.NOT_FOUND
                        : HttpStatus.BAD_REQUEST;
        String detail =
                ex instanceof BusinessRuleException
                        ? ex.getMessage()
                        : ex instanceof DataIntegrityViolationException
                                ? "Check for duplicate codes, batch numbers or invalid amounts."
                                : "Check all required fields, quantities and dates.";
        if (req.getRequestURI().startsWith("/api/"))
            return ResponseEntity.status(code).body(ProblemDetail.forStatusAndDetail(code, detail));
        var view = new ModelAndView("error");
        view.setStatus(code);
        view.addObject("status", code.value());
        view.addObject("detail", detail);
        return view;
    }
}
