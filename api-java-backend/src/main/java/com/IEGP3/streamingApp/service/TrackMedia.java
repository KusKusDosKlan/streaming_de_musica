package com.IEGP3.streamingApp.service;

import java.net.URI;
import java.nio.file.*;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.stereotype.Service;

@Service
public class TrackMedia {
  private final Path root;
  private final String origin;

  public TrackMedia(
      @Value("${app.audio-storage-dir}") String root,
      @Value("${MEDIA_COVER_ORIGIN:}") String origin) {
    this.root = Path.of(root).toAbsolutePath().normalize();
    this.origin = origin.strip();
  }

  public record Links(String demo, String art, String audio, String lyrics, String video) {}

  // O cliente escolhe a categoria. Os nomes dos arquivos ficam sob controle do servidor.
  private List<String> names(String kind) {
    return switch (kind) {
      case "audio" -> List.of("audio.mp3");
      case "lyrics" -> List.of("letra.lrc");
      case "video" -> List.of("clipe.mp4");
      case "cover" -> List.of("capa.webp", "capa.jpg", "capa.png", "capa.avif");
      default -> List.of();
    };
  }

  public Resource file(long id, String kind) {
    if (id < 1) return null;
    Path dir = root.resolve(Long.toString(id));
    if (!Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) return null;
    for (String name : names(kind)) {
      Path f = dir.resolve(name);
      if (Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS) && Files.isReadable(f))
        return new FileSystemResource(f);
    }
    return null;
  }

  private String link(long id, String kind, String fallback) {
    return file(id, kind) == null ? fallback : "/social/faixas/" + id + "/midia/" + kind;
  }

  private String albumArt(String url) {
    if (url == null) return null;
    if (url.matches("/art/(capas/)?[a-zA-Z0-9_-]+[.](webp|png|jpe?g|avif|svg)")) return url;
    // Só o navegador acessa a origem HTTPS configurada para as capas do catálogo.
    try {
      URI uri = URI.create(url);
      if ("https".equals(uri.getScheme())
          && uri.getHost() != null
          && uri.getUserInfo() == null
          && uri.getRawQuery() == null
          && uri.getFragment() == null
          && ("https://" + uri.getRawAuthority()).equalsIgnoreCase(origin)) return url;
    } catch (IllegalArgumentException ignored) {
      // Uma URL inválida não deve impedir a leitura do catálogo.
    }
    return null;
  }

  private String demoAsset(String demo, String suffix) {
    if (demo == null) return null;
    String path = "/preview/" + demo + suffix;
    return new ClassPathResource("static" + path).exists() ? path : null;
  }

  public Links resolve(long id, String demo, String cover) {
    String art = albumArt(cover);
    return new Links(
        demo,
        link(id, "cover", art != null ? art : demoAsset(demo, ".jpg")),
        link(id, "audio", demo == null ? null : "/preview/" + demo + ".mp3"),
        link(id, "lyrics", demoAsset(demo, ".lrc")),
        link(id, "video", demoAsset(demo, ".mp4")));
  }
}
