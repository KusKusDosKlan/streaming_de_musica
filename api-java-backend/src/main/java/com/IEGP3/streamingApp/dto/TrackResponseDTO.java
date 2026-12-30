package com.IEGP3.streamingApp.dto;

import com.IEGP3.streamingApp.dto.Catalog.*;
import com.IEGP3.streamingApp.model.Track;

public record TrackResponseDTO(
    long id,
    String title,
    ArtistRef artist,
    AlbumRef album,
    int durationSeconds,
    Short bitrateKbps) {
  public TrackResponseDTO(Track track) {
    this(
        track.getId(),
        track.getTitle(),
        new ArtistRef(track.getArtist()),
        track.getAlbum() == null
            ? null
            : new AlbumRef(track.getAlbum().getId(), track.getAlbum().getTitle()),
        track.getDurationSeconds(),
        track.getBitrateKbps());
  }
}
