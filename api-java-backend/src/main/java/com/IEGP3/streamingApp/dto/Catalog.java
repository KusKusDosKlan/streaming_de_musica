package com.IEGP3.streamingApp.dto;

import com.IEGP3.streamingApp.model.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import org.hibernate.validator.constraints.URL;
import org.springframework.data.domain.Page;

public final class Catalog {
  private Catalog() {}

  public record ArtistInput(
      @NotBlank @Size(max = 150) String name,
      @Size(max = 2000) String bio,
      @Size(max = 255) @URL @Pattern(regexp = "https?://[^\\s]+") String photoUrl) {}

  public record AlbumInput(
      @NotBlank @Size(max = 150) String title,
      @NotNull @Positive Long artistId,
      @Size(max = 255) @URL @Pattern(regexp = "https?://[^\\s]+") String coverUrl,
      LocalDate releaseDate) {}

  public record ArtistRef(long id, String name) {
    public ArtistRef(Artist a) {
      this(a.getId(), a.getName());
    }
  }

  public record AlbumRef(long id, String title) {}

  public record ArtistView(long id, String name, String bio, String photoUrl) {
    public ArtistView(Artist a) {
      this(a.getId(), a.getName(), a.getBio(), a.getPhotoUrl());
    }
  }

  public record AlbumView(
      long id, String title, ArtistRef artist, String coverUrl, LocalDate releaseDate) {
    public AlbumView(Album a) {
      this(
          a.getId(),
          a.getTitle(),
          new ArtistRef(a.getArtist()),
          a.getCoverUrl(),
          a.getReleaseDate());
    }
  }

  public record Results<T>(List<T> items, int page, int size, long totalElements, int totalPages) {
    public Results(Page<T> p) {
      this(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
  }
}
