package com.IEGP3.streamingApp.controller.web;

import com.IEGP3.streamingApp.config.SecurityConfig.Listener;
import com.IEGP3.streamingApp.service.*;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("demo")
@RequestMapping("/social/salas/{id}/jam")
public class DemoJamController {
  private final Conversations chat;
  private final JdbcTemplate db;
  private final Map<Long, State> rooms = new HashMap<>();

  public DemoJamController(Conversations chat, JdbcTemplate db) {
    this.chat = chat;
    this.db = db;
  }

  public record State(
      long host, List<Long> queue, boolean playing, double position, long updated) {}

  public record Command(String action, Long track, boolean playing, double position) {}

  private State active(long id) {
    long cutoff = System.currentTimeMillis() - 120000;
    rooms.values().removeIf(s -> s.updated() < cutoff);
    return rooms.get(id);
  }

  @GetMapping
  public synchronized State read(@AuthenticationPrincipal Listener me, @PathVariable long id) {
    chat.authorize(me.id(), id);
    return active(id);
  }

  @PostMapping
  public synchronized State change(
      @AuthenticationPrincipal Listener me, @PathVariable long id, @RequestBody Command command) {
    chat.authorize(me.id(), id);
    var state = active(id);
    long now = System.currentTimeMillis();
    String action = command.action();
    if ("create".equals(action) || "add".equals(action)) {
      if (command.track() == null
          || db.queryForObject(
                  "SELECT COUNT(*) FROM tracks WHERE id=? AND file_path IN"
                      + " ('demo/0','demo/1','demo/2')",
                  Integer.class,
                  command.track())
              != 1) throw Problem.validation("Selecione uma prévia da demonstração.");
    }
    if ("create".equals(action)) {
      if (state != null) throw Problem.validation("Já existe uma Jam nesta conversa.");
      state = new State(me.id(), List.of(command.track()), true, 0, now);
      chat.send(
          me.id(), id, "Convite para ouvir juntos! Entre na Jam pelo botão desta conversa.", null);
    } else if (state == null) {
      throw Problem.validation("A Jam terminou.");
    } else if ("add".equals(action)) {
      var queue = new ArrayList<>(state.queue());
      if (queue.size() >= 20) throw Problem.validation("A fila está cheia.");
      queue.add(command.track());
      state =
          new State(
              state.host(), List.copyOf(queue), state.playing(), state.position(), state.updated());
    } else if (state.host() != me.id()) {
      throw new Problem(403, "FORBIDDEN", "Apenas o anfitrião controla a Jam.");
    } else if ("stop".equals(action)) {
      rooms.remove(id);
      return null;
    } else if ("next".equals(action)) {
      if (state.queue().size() == 1) {
        rooms.remove(id);
        return null;
      }
      state =
          new State(
              me.id(), List.copyOf(state.queue().subList(1, state.queue().size())), true, 0, now);
    } else if ("sync".equals(action)
        && Double.isFinite(command.position())
        && command.position() >= 0
        && command.position() <= 24) {
      state = new State(me.id(), state.queue(), command.playing(), command.position(), now);
    } else throw Problem.validation("Comando inválido.");
    rooms.put(id, state);
    return state;
  }
}
