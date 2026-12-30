package com.IEGP3.streamingApp.model;

import jakarta.persistence.*;

@Entity
@Table(name = "tracks")
public class Track {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String title;

  @ManyToOne(optional = false)
  private Artist artist;

  @ManyToOne(optional = true)
  private Album album;

  private Integer durationSeconds;
  @com.fasterxml.jackson.annotation.JsonIgnore private String filePath;
  private Short bitrateKbps;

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

  public Album getAlbum() {
    return album;
  }

  public void setAlbum(Album value) {
    album = value;
  }

  public Integer getDurationSeconds() {
    return durationSeconds;
  }

  public void setDurationSeconds(Integer value) {
    durationSeconds = value;
  }

  public String getFilePath() {
    return filePath;
  }

  public void setFilePath(String value) {
    filePath = value;
  }

  public Short getBitrateKbps() {
    return bitrateKbps;
  }

  public void setBitrateKbps(Short value) {
    bitrateKbps = value;
  }
}
