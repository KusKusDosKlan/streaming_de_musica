package com.IEGP3.streamingApp.repository;

import com.IEGP3.streamingApp.model.Album;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlbumRepository extends JpaRepository<Album, Long> {
  boolean existsByArtistId(long id);
}
