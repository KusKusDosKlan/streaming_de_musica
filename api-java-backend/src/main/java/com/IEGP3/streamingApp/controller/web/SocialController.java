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

  public record Profile(
      @NotBlank @Size(max = 120) String name, @Size(max = 400) String bio, String photo) {}

  @PostMapping("/perfil")
  public void profile(@AuthenticationPrincipal Listener me, @Valid @RequestBody Profile input) {
    if (input.name().strip().length() < 2)
      throw Problem.validation("Use pelo menos duas letras no nome.");
    byte[] photo = null;
    if (input.photo() != null) {
      try {
        if (input.photo().length() > 700000) throw new IllegalArgumentException();
        photo = Base64.getDecoder().decode(input.photo());
        if (photo.length < 4 || photo[0] != (byte) 255 || photo[1] != (byte) 216)
          throw new IllegalArgumentException();
      } catch (IllegalArgumentException ex) {
        throw Problem.validation("Selecione outra foto.");
      }
    }
    db.update(
        "UPDATE users SET name=?, bio=?, avatar=COALESCE(?,avatar) WHERE id=?",
        input.name().strip(),
        input.bio(),
        photo,
        me.id());
  }

  @GetMapping(value = "/foto", produces = "image/jpeg")
  public byte[] photo(@AuthenticationPrincipal Listener me) {
    return db.queryForObject("SELECT avatar FROM users WHERE id=?", byte[].class, me.id());
  }
}
