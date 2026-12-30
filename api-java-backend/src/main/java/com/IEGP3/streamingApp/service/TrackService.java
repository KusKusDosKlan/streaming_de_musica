package com.IEGP3.streamingApp.service;

import com.IEGP3.streamingApp.dto.Catalog.*;
import com.IEGP3.streamingApp.dto.TrackResponseDTO;
import com.IEGP3.streamingApp.model.*;
import com.IEGP3.streamingApp.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TrackService {
  private final TrackRepository tracks;
  private final ArtistRepository artists;
  private final AlbumRepository albums;

  public TrackService(TrackRepository tracks, ArtistRepository artists, AlbumRepository albums) {
    this.tracks = tracks;
    this.artists = artists;
    this.albums = albums;
  }

  private PageRequest page(int page, int size, String sort, String property) {
    if (page < 0
        || size < 1
        || size > 50
        || (long) page * size > Integer.MAX_VALUE
        || !sort.matches("(id|" + property + "),(asc|desc)"))
      throw new Problem(400, "INVALID_PAGE_PARAMETERS", "Confira página, tamanho e ordenação.");
    var order =
        Sort.by(sort.startsWith("id,") ? new String[] {"id"} : new String[] {property, "id"});
    return PageRequest.of(
        page, size, sort.endsWith(",asc") ? order.ascending() : order.descending());
  }

  public java.util.Map<Long, String> previews(Results<TrackResponseDTO> list) {
    var ids = list.items().stream().map(TrackResponseDTO::id).toList();
    var result = new java.util.HashMap<Long, String>();
    for (Track t : tracks.findAllById(ids)) {
      if (t.getFilePath().matches("demo/[012]"))
        result.put(t.getId(), t.getFilePath().substring(5));
    }
    return result;
  }

  public java.util.Map<Long, String> artwork(Results<TrackResponseDTO> list) {
    var ids = list.items().stream().map(TrackResponseDTO::id).toList();
    var result = new java.util.HashMap<Long, String>();
    for (Track t : tracks.findAllById(ids)) {
      String cover = t.getAlbum() == null ? null : t.getAlbum().getCoverUrl();
      if (cover != null && cover.matches("/art/(capas/)?[a-zA-Z0-9_-]+[.](webp|png|jpe?g|svg)"))
        result.put(t.getId(), cover);
    }
    return result;
  }

  private long valid(long id) {
    if (id < 1) throw new Problem(400, "INVALID_ID", "Use um identificador positivo.");
    return id;
  }

  public Results<TrackResponseDTO> tracks(int p, int s, String sort) {
    return new Results<>(tracks.findAll(page(p, s, sort, "title")).map(TrackResponseDTO::new));
  }

  public Results<ArtistView> artists(int p, int s, String sort) {
    return new Results<>(artists.findAll(page(p, s, sort, "name")).map(ArtistView::new));
  }

  public Results<AlbumView> albums(int p, int s, String sort) {
    return new Results<>(albums.findAll(page(p, s, sort, "title")).map(AlbumView::new));
  }

  public TrackResponseDTO track(long id) {
    return new TrackResponseDTO(
        tracks
            .findById(valid(id))
            .orElseThrow(() -> new Problem(404, "TRACK_NOT_FOUND", "Faixa indisponível.")));
  }

  private Artist getArtist(long id) {
    return artists
        .findById(valid(id))
        .orElseThrow(() -> new Problem(404, "ARTIST_NOT_FOUND", "Artista inexistente."));
  }

  private Album getAlbum(long id) {
    return albums
        .findById(valid(id))
        .orElseThrow(() -> new Problem(404, "ALBUM_NOT_FOUND", "Álbum inexistente."));
  }

  public ArtistView artist(long id) {
    return new ArtistView(getArtist(id));
  }

  public AlbumView album(long id) {
    return new AlbumView(getAlbum(id));
  }

  @Transactional
  public ArtistView saveArtist(Long id, ArtistInput data) {
    Artist artist = id == null ? new Artist() : getArtist(id);
    artist.setName(data.name().strip());
    artist.setPhotoUrl(data.photoUrl());
    artist.setBio(data.bio());
    return new ArtistView(artists.save(artist));
  }

  @Transactional
  public AlbumView saveAlbum(Long id, AlbumInput data) {
    Album album = id == null ? new Album() : getAlbum(id);
    album.setArtist(getArtist(data.artistId()));
    album.setTitle(data.title().strip());
    album.setReleaseDate(data.releaseDate());
    album.setCoverUrl(data.coverUrl());
    return new AlbumView(albums.save(album));
  }

  @Transactional
  public void deleteArtist(long id) {
    Artist artist = getArtist(id);
    if (tracks.existsByArtistId(id) || albums.existsByArtistId(id)) throw Problem.dependencies();
    artists.delete(artist);
  }

  @Transactional
  public void deleteAlbum(long id) {
    Album album = getAlbum(id);
    if (tracks.existsByAlbumId(id)) throw Problem.dependencies();
    albums.delete(album);
  }
}
