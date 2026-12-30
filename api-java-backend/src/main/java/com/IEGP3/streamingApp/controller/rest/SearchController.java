package com.IEGP3.streamingApp.controller.rest;

import com.IEGP3.streamingApp.service.Problem;
import java.sql.*;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
public class SearchController {
  private final JdbcTemplate db;

  public SearchController(JdbcTemplate db) {
    this.db = db;
  }

  record Song(long id, String title, String artist, String album, String art, String demo) {}

  static final String SONGS = """
      SELECT t.id,t.title,a.name,b.title,b.cover_url,t.file_path
      FROM tracks t JOIN artists a ON a.id=t.artist_id
      LEFT JOIN albums b ON b.id=t.album_id
      """;

  static Song song(ResultSet rs, int row) throws SQLException {
    String cover = rs.getString(5);
    String file = rs.getString(6);
    return new Song(
        rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
        cover != null && cover.matches("/art/(capas/)?[a-zA-Z0-9_-]+[.](webp|png|jpe?g|svg)")
            ? cover : null,
        file.matches("demo/[012]") ? file.substring(5) : null);
  }

  record Results(List<Song> items, int page, boolean more) {}

  @GetMapping({"/api/v1/search", "/social/busca"})
  public Results search(@RequestParam String q, @RequestParam(defaultValue = "0") int page) {
    if (page < 0 || page > 100000 || q.length() > 150)
      throw Problem.validation("Confira a busca e a página.");
    String term = q.strip().replaceAll("\\s+", " ");
    term = "%" + term.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    var songs = db.query(SONGS + """
        WHERE t.title COLLATE utf8mb4_0900_ai_ci LIKE ? ESCAPE '!'
           OR a.name COLLATE utf8mb4_0900_ai_ci LIKE ? ESCAPE '!'
           OR b.title COLLATE utf8mb4_0900_ai_ci LIKE ? ESCAPE '!'
        ORDER BY t.title,t.id LIMIT 21 OFFSET ?
        """, SearchController::song, term, term, term, 20 * page);
    return new Results(songs.stream().limit(20).toList(), page, songs.size() > 20);
  }
}
