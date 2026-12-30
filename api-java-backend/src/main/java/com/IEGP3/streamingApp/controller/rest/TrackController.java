package com.IEGP3.streamingApp.controller.rest;

import com.IEGP3.streamingApp.dto.Catalog.*;
import com.IEGP3.streamingApp.dto.TrackResponseDTO;
import com.IEGP3.streamingApp.service.TrackService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class TrackController {
  private final TrackService service;

  public TrackController(TrackService service) {
    this.service = service;
  }

  @GetMapping("/tracks")
  public Results<TrackResponseDTO> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id,asc") String sort) {
    return service.tracks(page, size, sort);
  }

  @GetMapping("/tracks/{id}")
  public TrackResponseDTO track(@PathVariable long id) {
    return service.track(id);
  }

  @GetMapping({"/artists/{id}", "/admin/artists/{id}"})
  public ArtistView artist(@PathVariable long id) {
    return service.artist(id);
  }

  @GetMapping({"/albums/{id}", "/admin/albums/{id}"})
  public AlbumView album(@PathVariable long id) {
    return service.album(id);
  }
}
