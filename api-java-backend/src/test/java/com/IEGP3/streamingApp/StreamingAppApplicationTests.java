package com.IEGP3.streamingApp;

import static org.junit.jupiter.api.Assertions.*;

import com.IEGP3.streamingApp.security.Attempts;
import com.IEGP3.streamingApp.service.Problem;
import org.junit.jupiter.api.Test;

class StreamingAppApplicationTests {
  @Test
  void blocksRepeatedFailuresWithoutBlockingOtherAccounts() {
    var attempts = new Attempts();
    for (int i = 0; i < 5; i++) attempts.fail("a@example.test", "localhost");
    assertEquals(
        429,
        assertThrows(Problem.class, () -> attempts.check("a@example.test", "localhost")).status);
    attempts.check("b@example.test", "localhost");
    attempts.success("a@example.test");
    attempts.check("a@example.test", "localhost");
  }

  @Test
  void blocksRepeatedFailuresAcrossAccountsFromOneAddress() {
    var attempts = new Attempts();
    for (int i = 0; i < 25; i++) attempts.fail(i + "@example.test", "localhost");
    assertThrows(Problem.class, () -> attempts.check("other@example.test", "localhost"));
  }
}
