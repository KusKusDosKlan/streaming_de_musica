package com.IEGP3.streamingApp.model;

import jakarta.persistence.*;

@Entity
@Table(name = "artists")
public class Artist {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String name;

  @Column(columnDefinition = "TEXT")
  private String bio;

  private String photoUrl;

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(String value) {
    name = value;
  }

  public String getBio() {
    return bio;
  }

  public void setBio(String value) {
    bio = value;
  }

  public String getPhotoUrl() {
    return photoUrl;
  }

  public void setPhotoUrl(String value) {
    photoUrl = value;
  }
}
