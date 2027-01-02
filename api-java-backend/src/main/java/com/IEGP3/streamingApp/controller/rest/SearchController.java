package com.IEGP3.streamingApp.controller.rest;

import com.IEGP3.streamingApp.service.Problem;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
public class SearchController {
  private final JdbcTemplate db;

  private final SongMapper mapper;

  public SearchController(JdbcTemplate db, SongMapper mapper) {
    this.mapper = mapper;
    this.db = db;
  }

  record Results(List<SongMapper.Song> items, int page, boolean more) {}

  @GetMapping({"/api/v1/search", "/social/busca"})
  public Results search(@RequestParam String q, @RequestParam(defaultValue = "0") int page) {
    if (page < 0 || page > 100000 || q.length() > 150)
      throw Problem.validation("Confira a busca e a página.");
    String term = q.strip().replaceAll("\\s+", " ");
    term = "%" + term.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    var songs =
        db.query(
            SongMapper.SONGS
                + """
                WHERE t.title COLLATE utf8mb4_0900_ai_ci LIKE ? ESCAPE '!'
                   OR a.name COLLATE utf8mb4_0900_ai_ci LIKE ? ESCAPE '!'
                   OR b.title COLLATE utf8mb4_0900_ai_ci LIKE ? ESCAPE '!'
                ORDER BY t.title,t.id LIMIT 21 OFFSET ?
                """,
            mapper,
            term,
            term,
            term,
            20 * page);
    return new Results(songs.stream().limit(20).toList(), page, songs.size() > 20);
  }
}
