package com.IEGP3.streamingApp.repository;

import com.IEGP3.streamingApp.model.Track;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackRepository extends JpaRepository<Track, Long> {
  boolean existsByArtistId(long id);

  boolean existsByAlbumId(long id);
}
