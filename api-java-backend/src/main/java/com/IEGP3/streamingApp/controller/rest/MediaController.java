package com.IEGP3.streamingApp.controller.rest;

import com.IEGP3.streamingApp.repository.TrackRepository;
import com.IEGP3.streamingApp.service.TrackMedia;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class MediaController {
  private final TrackRepository tracks;
  private final TrackMedia media;

  public MediaController(TrackRepository tracks, TrackMedia media) {
    this.tracks = tracks;
    this.media = media;
  }

  // O Spring MVC atende os intervalos de bytes sem carregar o clipe inteiro na memória.
  @GetMapping({"/social/faixas/{id}/midia/{kind}", "/api/v1/tracks/{id}/media/{kind}"})
  public ResponseEntity<Resource> read(@PathVariable long id, @PathVariable String kind) {
    Resource file = id > 0 && tracks.existsById(id) ? media.file(id, kind) : null;
    if (file == null) return ResponseEntity.notFound().build();
    MediaType type =
        switch (kind) {
          case "audio" -> MediaType.parseMediaType("audio/mpeg");
          case "lyrics" -> MediaType.parseMediaType("text/plain;charset=UTF-8");
          case "video" -> MediaType.parseMediaType("video/mp4");
          default -> MediaTypeFactory.getMediaType(file).orElse(MediaType.APPLICATION_OCTET_STREAM);
        };
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(type).body(file);
  }
}
