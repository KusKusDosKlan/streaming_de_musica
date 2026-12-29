package com.IEGP3.streamingApp.controller.admin;

import static org.springframework.http.HttpStatus.NO_CONTENT;

import com.IEGP3.streamingApp.dto.Catalog.*;
import com.IEGP3.streamingApp.service.TrackService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {
  private final TrackService service;

  public AdminCatalogController(TrackService service) {
    this.service = service;
  }

  @GetMapping("/artists")
  public Results<ArtistView> artists(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id,asc") String sort) {
    return service.artists(page, size, sort);
  }

  @PostMapping("/artists")
  public ResponseEntity<ArtistView> createArtist(@Valid @RequestBody ArtistInput input) {
    var data = service.saveArtist(null, input);
    return ResponseEntity.created(URI.create("/api/v1/admin/artists/" + data.id())).body(data);
  }

  @PutMapping("/artists/{id}")
  public ArtistView updateArtist(@PathVariable long id, @Valid @RequestBody ArtistInput input) {
    return service.saveArtist(id, input);
  }

  @DeleteMapping("/artists/{id}")
  @ResponseStatus(NO_CONTENT)
  public void deleteArtist(@PathVariable long id) {
    service.deleteArtist(id);
  }

  @GetMapping("/albums")
  public Results<AlbumView> albums(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id,asc") String sort) {
    return service.albums(page, size, sort);
  }

  @PostMapping("/albums")
  public ResponseEntity<AlbumView> createAlbum(@Valid @RequestBody AlbumInput input) {
    var data = service.saveAlbum(null, input);
    return ResponseEntity.created(URI.create("/api/v1/admin/albums/" + data.id())).body(data);
  }

  @PutMapping("/albums/{id}")
  public AlbumView updateAlbum(@PathVariable long id, @Valid @RequestBody AlbumInput input) {
    return service.saveAlbum(id, input);
  }

  @DeleteMapping("/albums/{id}")
  @ResponseStatus(NO_CONTENT)
  public void deleteAlbum(@PathVariable long id) {
    service.deleteAlbum(id);
  }
}
