package com.IEGP3.streamingApp.controller.rest;

import com.IEGP3.streamingApp.config.SecurityConfig.Listener;
import com.IEGP3.streamingApp.service.Problem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/social/biblioteca", "/api/v1/library"})
@Transactional
public class LibraryController {
  private final JdbcTemplate db;

  private final SongMapper songs;

  public LibraryController(JdbcTemplate db, SongMapper songs) {
    this.songs = songs;
    this.db = db;
  }

  private long owner(Object principal) {
    if (principal instanceof Listener listener) return listener.id();
    if (principal instanceof Jwt jwt) return Long.parseLong(jwt.getSubject());
    throw new Problem(401, "LOGIN_REQUIRED", "Entre novamente.");
  }

  public record Details(
      @NotBlank @Size(max = 120) String name,
      @NotNull @Size(max = 300) String description,
      @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}") String color,
      @Size(max = 80) @Pattern(regexp = "/art/(capas/[a-z0-9-]+[.]webp|previa-[012][.]svg)") String art,
      @PositiveOrZero int revision) {}

  record Shelf(long id, String name, String description, String color, String art, int revision, int size) {}

  public record Order(@PositiveOrZero int revision,
                      @NotNull @Size(max = 250) List<@NotNull @Positive Long> tracks) {}

  public record Heart(@NotNull Boolean liked) {}

  private void lock(long user, long id, int revision) {
    var existing = db.queryForList(
        "SELECT revision FROM playlists WHERE id=? AND user_id=? FOR UPDATE", Integer.class,
        id, user);
    if (existing.isEmpty())
      throw new Problem(404, "NOT_FOUND", "Playlist indisponível.");
    if (existing.get(0) != revision)
      throw new Problem(409, "UPDATED", "A playlist mudou. Reabra antes de editar.");
  }

  @GetMapping
  @Transactional(readOnly = true)
  public Map<String, Object> home(@AuthenticationPrincipal Object principal) {
    long user = owner(principal);
    var lists = db.query("""
        SELECT p.id,p.name,p.description,p.color,p.artwork,p.revision,
               (SELECT COUNT(*) FROM playlist_tracks pt WHERE pt.playlist_id=p.id)
        FROM playlists p WHERE p.user_id=? ORDER BY p.id DESC
        """, (rs, n) -> new Shelf(rs.getLong(1), rs.getString(2), rs.getString(3),
        rs.getString(4), rs.getString(5), rs.getInt(6), rs.getInt(7)), user);
    var likes = db.query(SongMapper.SONGS + """
        JOIN liked_tracks l ON l.track_id=t.id WHERE l.user_id=?
        ORDER BY l.saved_at DESC,t.id DESC
        """, songs, user);
    return Map.of("lists", lists, "likes", likes);
  }

  @GetMapping("/lists/{id}")
  @Transactional(readOnly = true)
  public List<SongMapper.Song> tracks(
      @AuthenticationPrincipal Object principal, @PathVariable long id) {
    long user = owner(principal);
    if (db.queryForList("SELECT id FROM playlists WHERE id=? AND user_id=?", Long.class, id, user)
        .isEmpty()) throw new Problem(404, "NOT_FOUND", "Playlist indisponível.");
    return db.query(SongMapper.SONGS + """
        JOIN playlist_tracks pt ON pt.track_id=t.id
        JOIN playlists p ON p.id=pt.playlist_id
        WHERE p.id=? AND p.user_id=? ORDER BY pt.position,pt.id
        """, songs, id, user);
  }

  @PostMapping("/lists")
  public long create(@AuthenticationPrincipal Object principal, @Valid @RequestBody Details d) {
    db.update("""
        INSERT INTO playlists(user_id,name,description,color,artwork) VALUES (?,?,?,?,?)
        """, owner(principal), d.name().strip(), d.description().strip(), d.color(), d.art());
    return db.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
  }

  @PostMapping("/lists/{id}")
  public void edit(@AuthenticationPrincipal Object principal, @PathVariable long id,
                   @Valid @RequestBody Details d) {
    long user = owner(principal);
    lock(user, id, d.revision());
    db.update("""
        UPDATE playlists SET name=?,description=?,color=?,artwork=?,revision=revision+1
        WHERE id=? AND user_id=?
        """, d.name().strip(), d.description().strip(), d.color(), d.art(), id, user);
  }

  @PostMapping("/lists/{id}/delete")
  public void remove(@AuthenticationPrincipal Object principal, @PathVariable long id,
                     @RequestParam int revision) {
    long user = owner(principal);
    lock(user, id, revision);
    db.update("DELETE FROM playlists WHERE id=? AND user_id=?", id, user);
  }

  @PostMapping("/lists/{id}/tracks")
  public void order(@AuthenticationPrincipal Object principal, @PathVariable long id,
                    @Valid @RequestBody Order input) {
    long user = owner(principal);
    lock(user, id, input.revision());
    var ids = input.tracks();
    if (new HashSet<>(ids).size() != ids.size())
      throw Problem.validation("Uma faixa só pode aparecer uma vez.");
    if (!ids.isEmpty()) {
      String marks = String.join(",", Collections.nCopies(ids.size(), "?"));
      int found = db.queryForObject("SELECT COUNT(*) FROM tracks WHERE id IN (" + marks + ")",
          Integer.class, ids.toArray());
      if (found != ids.size()) throw Problem.validation("Uma faixa saiu do catálogo. Reabra a lista.");
    }
    db.update("DELETE FROM playlist_tracks WHERE playlist_id=?", id);
    List<Object[]> rows = new ArrayList<>();
    for (int n = 0; n < ids.size(); n++) rows.add(new Object[]{id, ids.get(n), n});
    if (!rows.isEmpty())
      db.batchUpdate("INSERT INTO playlist_tracks(playlist_id,track_id,position) VALUES (?,?,?)", rows);
    db.update("UPDATE playlists SET revision=revision+1 WHERE id=? AND user_id=?", id, user);
  }

  @PostMapping("/likes/{id}")
  public void heart(@AuthenticationPrincipal Object principal, @PathVariable long id,
                    @Valid @RequestBody Heart heart) {
    long user = owner(principal);
    if (!heart.liked()) {
      db.update("DELETE FROM liked_tracks WHERE user_id=? AND track_id=?", user, id);
      return;
    }
    if (db.update("""
        INSERT INTO liked_tracks(user_id,track_id)
        SELECT ?,id FROM tracks WHERE id=? ON DUPLICATE KEY UPDATE saved_at=saved_at
        """, user, id) == 0 && db.queryForList(
          "SELECT track_id FROM liked_tracks WHERE user_id=? AND track_id=?",
          Long.class, user, id).isEmpty())
      throw new Problem(404, "NOT_FOUND", "Faixa indisponível.");
  }
}
