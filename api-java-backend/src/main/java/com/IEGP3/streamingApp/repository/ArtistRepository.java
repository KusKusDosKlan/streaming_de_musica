package com.IEGP3.streamingApp.repository;

import com.IEGP3.streamingApp.model.Artist;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArtistRepository extends JpaRepository<Artist, Long> {}
