package com.IEGP3.streamingApp;

import static org.junit.jupiter.api.Assertions.*;

import com.IEGP3.streamingApp.service.TrackMedia;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TrackMediaTests {
  @TempDir Path storage;

  @Test
  void onlyKnownFilesForTheTrack() throws Exception {
    var media = new TrackMedia(storage.toString(), "");
    var dir = Files.createDirectory(storage.resolve("7"));
    for (String name : new String[] {"letra.lrc", "capa.png", "clipe.mp4", "audio.mp3"})
      Files.createFile(dir.resolve(name));
    var links = media.resolve(7, null, null);
    assertEquals("/social/faixas/7/midia/cover", links.art());
    assertEquals("/social/faixas/7/midia/lyrics", links.lyrics());
    assertEquals("/social/faixas/7/midia/video", links.video());
    assertEquals("/social/faixas/7/midia/audio", links.audio());
    assertNull(media.file(8, "audio"));
    assertNull(media.file(7, "../audio.mp3"));
    assertNull(media.resolve(8, null, null).lyrics());
    assertNull(media.resolve(8, null, null).video());
  }

  @Test
  void packagedDemosHaveAllAssetsAndLocalFilesTakePriority() throws Exception {
    var media = new TrackMedia(storage.toString(), "");
    for (int i = 0; i < 3; i++) {
      var links = media.resolve(7, String.valueOf(i), null);
      String base = "/preview/" + i;
      assertEquals(base + ".jpg", links.art());
      assertEquals(base + ".mp3", links.audio());
      assertEquals(base + ".lrc", links.lyrics());
      assertEquals(base + ".mp4", links.video());
      for (String url : java.util.List.of(links.art(), links.audio(), links.lyrics(), links.video()))
        assertNotNull(getClass().getResource("/static" + url), url);
    }
    Files.createFile(Files.createDirectory(storage.resolve("7")).resolve("letra.lrc"));
    var own = media.resolve(7, "0", null);
    assertEquals("/social/faixas/7/midia/lyrics", own.lyrics());
    assertEquals("/preview/0.mp4", own.video());
  }

  @Test
  void onlyConfiguredAlbumOrigin() {
    var media = new TrackMedia(storage.toString(), "https://capas.example");
    String url = "https://capas.example/discos/verde.webp";
    assertEquals(url, media.resolve(4, null, url).art());
    assertNull(media.resolve(4, null, "https://outra.example/foto").art());
    assertNull(media.resolve(4, null, url + "?assinatura=teste").art());
    assertEquals("/art/capas/novo.png", media.resolve(4, null, "/art/capas/novo.png").art());
  }
}
