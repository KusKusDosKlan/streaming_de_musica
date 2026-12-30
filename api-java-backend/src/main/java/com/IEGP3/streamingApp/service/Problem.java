package com.IEGP3.streamingApp.service;

public class Problem extends RuntimeException {
  public final int status;
  public final String code;

  public Problem(int status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  public static Problem validation(String message) {
    return new Problem(400, "VALIDATION_ERROR", message);
  }

  public static Problem dependencies() {
    return new Problem(409, "RESOURCE_HAS_DEPENDENCIES", "Remova os vínculos antes de excluir.");
  }
}
