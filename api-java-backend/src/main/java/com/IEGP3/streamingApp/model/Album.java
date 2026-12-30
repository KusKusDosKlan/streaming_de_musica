package com.IEGP3.streamingApp.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "albums")
public class Album {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String title;

  @ManyToOne(optional = false)
  private Artist artist;

  private String coverUrl;
  private LocalDate releaseDate;

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String value) {
    title = value;
  }

  public Artist getArtist() {
    return artist;
  }

  public void setArtist(Artist value) {
    artist = value;
  }

  public String getCoverUrl() {
    return coverUrl;
  }

  public void setCoverUrl(String value) {
    coverUrl = value;
  }

  public LocalDate getReleaseDate() {
    return releaseDate;
  }

  public void setReleaseDate(LocalDate value) {
    releaseDate = value;
  }
}
