package com.IEGP3.streamingApp.controller.rest;

import com.IEGP3.streamingApp.service.TrackMedia;
import java.sql.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

@Component
final class SongMapper implements RowMapper<SongMapper.Song> {
  private final TrackMedia media;

  SongMapper(TrackMedia media) {
    this.media = media;
  }

  record Song(
      long id,
      String title,
      String artist,
      String album,
      String art,
      String demo,
      String audio,
      String lyrics,
      String video) {}

  static final String SONGS =
      """
      SELECT t.id,t.title,a.name,b.title,b.cover_url,t.file_path
      FROM tracks t JOIN artists a ON a.id=t.artist_id
      LEFT JOIN albums b ON b.id=t.album_id
      """;

  @Override
  public Song mapRow(ResultSet rs, int row) throws SQLException {
    String cover = rs.getString(5);
    String file = rs.getString(6);
    String demo = file.matches("demo/[012]") ? file.substring(5) : null;
    var links = media.resolve(rs.getLong(1), demo, cover);
    return new Song(
        rs.getLong(1),
        rs.getString(2),
        rs.getString(3),
        rs.getString(4),
        links.art(),
        demo,
        links.audio(),
        links.lyrics(),
        links.video());
  }
}
