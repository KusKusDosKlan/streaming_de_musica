package com.IEGP3.streamingApp.controller;

import com.IEGP3.streamingApp.service.Problem;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(annotations = RestController.class)
public class ApiErrors {
  @ExceptionHandler(Problem.class)
  ResponseEntity<?> response(Problem error) {
    return ResponseEntity.status(error.status)
        .body(Map.of("error", error.code, "message", error.getMessage()));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<?> conflict() {
    return response(Problem.dependencies());
  }

  @ExceptionHandler({
    MethodArgumentNotValidException.class,
    HttpMessageNotReadableException.class,
    MissingServletRequestParameterException.class,
    MethodArgumentTypeMismatchException.class
  })
  ResponseEntity<?> invalid(Exception error) {
    if (error.getCause() instanceof UnrecognizedPropertyException)
      return response(new Problem(400, "FIELD_NOT_ALLOWED", "Campo não permitido."));
    if (error instanceof MethodArgumentTypeMismatchException type)
      return response(
          new Problem(
              400,
              "id".equals(type.getName()) ? "INVALID_ID" : "INVALID_PAGE_PARAMETERS",
              "Confira os parâmetros."));
    return response(Problem.validation("Confira os campos informados."));
  }
}
