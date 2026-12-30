package com.IEGP3.streamingApp.controller.web;

import com.IEGP3.streamingApp.config.SecurityConfig.Listener;
import com.IEGP3.streamingApp.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/social")
public class SocialController {
  private final Conversations chat;
  private final JdbcTemplate db;

  public SocialController(Conversations chat, JdbcTemplate db) {
    this.chat = chat;
    this.db = db;
  }

  public record Contact(@NotBlank String query) {}

  public record Room(@NotNull List<Long> people, String title) {}

  public record Message(String body, Long track) {}

  @GetMapping
  public Map<String, Object> state(@AuthenticationPrincipal Listener me) {
    return Map.of("contacts", chat.contacts(me.id()), "rooms", chat.rooms(me.id()));
  }

  @PostMapping("/contatos")
  public void add(@AuthenticationPrincipal Listener me, @Valid @RequestBody Contact input) {
    chat.add(me.id(), input.query());
  }

  @PostMapping("/salas")
  public long room(@AuthenticationPrincipal Listener me, @Valid @RequestBody Room input) {
    return chat.open(me.id(), input.people(), input.title());
  }

  @GetMapping("/salas/{id}")
  public List<Map<String, Object>> history(
      @AuthenticationPrincipal Listener me, @PathVariable long id) {
    return chat.history(me.id(), id);
  }

  @PostMapping("/salas/{id}")
  public void send(
      @AuthenticationPrincipal Listener me, @PathVariable long id, @RequestBody Message input) {
    chat.send(me.id(), id, input.body(), input.track());
  }
}
