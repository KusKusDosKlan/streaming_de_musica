package com.IEGP3.streamingApp.security;

import com.IEGP3.streamingApp.service.Problem;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class Attempts {
  private record Window(long until, int count) {}

  private final Map<String, Window> attempts = new HashMap<>();

  public synchronized void check(String email, String ip) {
    attempts.values().removeIf(v -> v.until <= System.currentTimeMillis());
    if (count(email) >= 5 || count(ip) >= 25 || attempts.size() >= 20000)
      throw new Problem(429, "TOO_MANY_ATTEMPTS", "Muitas tentativas. Aguarde um minuto.");
  }

  private int count(String key) {
    return attempts.getOrDefault(key, new Window(0, 0)).count;
  }

  public synchronized void fail(String email, String ip) {
    for (String key : List.of(email, ip))
      attempts.compute(
          key,
          (k, v) ->
              v == null
                  ? new Window(System.currentTimeMillis() + 60000, 1)
                  : new Window(v.until, v.count + 1));
  }

  public synchronized void success(String email) {
    attempts.remove(email);
  }
}
