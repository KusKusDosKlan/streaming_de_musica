package com.IEGP3.streamingApp;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.*;
import jakarta.mail.internet.MimeMessage;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:mysql://[^/]+/streaming_ci([?].*)?")
class MySqlTests {
  @TempDir static Path storage;

  @DynamicPropertySource
  static void isolatedMedia(DynamicPropertyRegistry registry) {
    registry.add("app.audio-storage-dir", () -> storage.toString());
  }

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate db;
  @MockitoBean JavaMailSenderImpl mail;
  private final String email = "listener-" + UUID.randomUUID() + "@example.test";
  private final String password = UUID.randomUUID().toString();
  private final Map<String, String> credentials = Map.of("email", email, "password", password);
  private static final String ADMIN = "/api/v1/admin/", TRACKS = "/api/v1/tracks";

  @Test
  void accountPagesRenderTheirFormAndCsrfProtection() throws Exception {
    for (String path :
        List.of("/login", "/cadastro", "/confirmar-email", "/recuperar", "/redefinir-senha")) {
      String html =
          mvc.perform(get(path).servletPath(path))
              .andExpect(status().isOk())
              .andExpect(view().name("auth"))
              .andReturn()
              .getResponse()
              .getContentAsString();
      assertTrue(html.contains("action=\"" + path + "\""), path);
      assertTrue(html.contains("name=\"_csrf\""), path);
      assertTrue(html.contains("src=\"/art/disco.svg\""), path);
      assertFalse(html.contains(".webp"), path);
      String next = path.equals("/login") ? "/cadastro" : "/login";
      assertTrue(html.contains("href=\"" + next + "\""), path);
      assertEquals(path.equals("/cadastro"), html.contains("name=\"handle\""), path);
      assertEquals(path.equals("/login"), html.contains("name=\"username\""), path);
      assertEquals(
          path.equals("/redefinir-senha") || path.equals("/confirmar-email"),
          html.contains("name=\"token\""),
          path);
      mvc.perform(post(path)).andExpect(status().isForbidden());
    }
  }

  @Test
  void anonymousVisitorsCanLoadTheMarkAndTheOpening() throws Exception {
    for (String path :
        List.of("/art/disco.svg", "/css/conta.css", "/js/abertura.js", "/js/auth.js")) {
      mvc.perform(get(path)).andExpect(status().isOk());
    }
    mvc.perform(get("/catalogo")).andExpect(redirectedUrlPattern("**/login"));
  }

  private JsonNode request(MockHttpServletRequestBuilder req, Object payload, int code)
      throws Exception {
    if (payload != null)
      req.contentType("application/json").content(json.writeValueAsBytes(payload));
    String response =
        mvc.perform(req)
            .andExpect(status().is(code))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return json.readTree(response);
  }

  private JsonNode auth(String path, Object body, int code) throws Exception {
    return request(post("/api/v1/auth/" + path), body, code);
  }

  @org.junit.jupiter.api.BeforeEach
  void createMail() {
    when(mail.createMimeMessage())
        .thenAnswer(call -> new MimeMessage(jakarta.mail.Session.getInstance(new Properties())));
  }

  private String deliveredText() throws Exception {
    var msg = ArgumentCaptor.forClass(MimeMessage.class);
    verify(mail).send(msg.capture());
    clearInvocations(mail);
    var delivered = msg.getValue();
    delivered.saveChanges();
    var parts = (jakarta.mail.Multipart) delivered.getContent();
    var alternatives = (jakarta.mail.Multipart) parts.getBodyPart(0).getContent();
    String plain = (String) alternatives.getBodyPart(0).getContent();
    String html = (String) alternatives.getBodyPart(1).getContent();
    assertTrue(html.contains("cid:disco"));
    assertTrue(parts.getBodyPart(1).isMimeType("image/png"));
    assertEquals(
        plain.contains("nova senha") ? "Redefina sua senha" : "Confirme seu e-mail",
        delivered.getSubject());
    return plain;
  }

  private String link() throws Exception {
    return deliveredText().split("token=")[1].split("\\s")[0];
  }

  private String digits() throws Exception {
    var match = java.util.regex.Pattern.compile("(?m)^[0-9]{6}$").matcher(deliveredText());
    assertTrue(match.find());
    return match.group();
  }

  private MockHttpSession registerWeb() throws Exception {
    var session = new MockHttpSession();
    mvc.perform(
            post("/cadastro")
                .session(session)
                .with(csrf())
                .param("name", "Pessoa")
                .param(
                    "handle", "t" + UUID.randomUUID().toString().substring(0, 8).replace("-", ""))
                .param("email", email)
                .param("password", password))
        .andExpect(redirectedUrl("/codigo"));
    return session;
  }

  @Test
  void codeIsScopedAndResetRequiresConfirmation() throws Exception {
    var s = registerWeb();
    String value = digits();
    mvc.perform(get("/codigo").session(s).servletPath("/codigo"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("one-time-code")));
    mvc.perform(post("/codigo").session(s).param("code", value)).andExpect(status().isForbidden());
    mvc.perform(post("/codigo").with(csrf()).param("code", value))
        .andExpect(redirectedUrl("/login"));
    mvc.perform(post("/codigo/novo").session(s).with(csrf()))
        .andExpect(model().attributeExists("problem"));
    mvc.perform(post("/codigo").session(s).with(csrf()).param("code", value))
        .andExpect(redirectedUrl("/login?confirmado"));
    mvc.perform(post("/codigo").session(s).with(csrf()).param("code", value))
        .andExpect(redirectedUrl("/login"));
    auth("login", credentials, 200);
    var session = new MockHttpSession();
    // Use outro destinatário na recuperação para respeitar o limite de envios por endereço.
    String other = "reset-" + email;
    auth("register", Map.of("email", other, "name", "Teste", "password", password), 201);
    auth("verify-email", Map.of("token", link()), 204);
    mvc.perform(post("/recuperar").with(csrf()).session(session).param("email", other))
        .andExpect(redirectedUrl("/codigo"));
    String otp = digits();
    String next = UUID.randomUUID().toString();
    mvc.perform(
            post("/redefinir-senha")
                .servletPath("/redefinir-senha")
                .session(session)
                .with(csrf())
                .param("password", next))
        .andExpect(model().attributeExists("problem"));
    mvc.perform(post("/codigo").session(session).with(csrf()).param("code", otp))
        .andExpect(redirectedUrl("/redefinir-senha"));
    mvc.perform(post("/redefinir-senha").session(session).with(csrf()).param("password", next))
        .andExpect(redirectedUrl("/login?redefinida"));
    auth("login", Map.of("email", other, "password", next), 200);
  }

  @Test
  void fiveWrongAttemptsInvalidateCode() throws Exception {
    var session = registerWeb();
    String value = digits();
    String wrong = value.equals("000000") ? "000001" : "000000";
    for (int i = 0; i < 5; i++)
      mvc.perform(post("/codigo").with(csrf()).session(session).param("code", wrong))
          .andExpect(model().attributeExists("problem"));
    mvc.perform(post("/codigo").with(csrf()).session(session).param("code", value))
        .andExpect(model().attributeExists("problem"));
    auth("login", credentials, 403);
  }

  @Test
  void codeExpiresAndUnknownEmailGetsSamePage() throws Exception {
    var session = registerWeb();
    String value = digits();
    db.update(
        "UPDATE verification_tokens SET expires_at=UTC_TIMESTAMP()-INTERVAL 1 MINUTE WHERE"
            + " user_id=(SELECT id FROM users WHERE email=?)",
        email);
    mvc.perform(post("/codigo").with(csrf()).session(session).param("code", value))
        .andExpect(model().attributeExists("problem"));
    mvc.perform(post("/recuperar").with(csrf()).param("email", "missing-" + email))
        .andExpect(redirectedUrl("/codigo"));
    verifyNoInteractions(mail);
  }

  private long signup() throws Exception {
    var form = Map.of("email", email, "name", "Teste", "password", password);
    var user = auth("register", form, 201);
    assertEquals("USER", user.path("role").asText());
    assertFalse(user.has("passwordHash"));
    auth("register", form, 409);
    auth("login", credentials, 403);
    var confirmation = Map.of("token", link());
    auth("verify-email", confirmation, 204);
    auth("verify-email", confirmation, 400);
    return user.get("id").asLong();
  }

  private String access(JsonNode login) {
    assertEquals(600, login.path("expiresIn").asInt());
    return "Bearer " + login.get("accessToken").asText();
  }

  private Map<String, String> refresh(JsonNode login) {
    return Map.of("refreshToken", login.get("refreshToken").asText());
  }

  @Test
  void sessionRotationAndAuthorization() throws Exception {
    signup();
    auth("login", Map.of("email", email, "password", "wrong"), 401);
    var login = auth("login", credentials, 200);
    String bearer = access(login);
    request(get(TRACKS), null, 401);
    request(get(TRACKS).header("Authorization", bearer + "extra"), null, 401);
    request(get(ADMIN + "artists").header("Authorization", bearer), null, 403);
    request(get(TRACKS + "?size=51").header("Authorization", bearer), null, 400);
    request(get(TRACKS + "?page=1000").header("Authorization", bearer), null, 200);
    var next = auth("refresh", refresh(login), 200);
    auth("refresh", refresh(login), 401);
    auth("logout", refresh(next), 204);
    auth("refresh", refresh(next), 401);
  }

  @Test
  void resetEndsSessionsAndRevokesRefreshTokens() throws Exception {
    signup();
    var login = auth("login", credentials, 200);
    var session =
        (MockHttpSession)
            mvc.perform(
                    post("/login")
                        .with(csrf())
                        .param("username", email)
                        .param("password", password))
                .andExpect(redirectedUrl("/catalogo"))
                .andReturn()
                .getRequest()
                .getSession(false);
    mvc.perform(get("/catalogo").session(session)).andExpect(status().isOk());
    mvc.perform(post("/social/contatos").session(session)).andExpect(status().isForbidden());
    mvc.perform(get("/social/salas/999999").session(session)).andExpect(status().isForbidden());
    var known = Map.of("email", email);
    var unknown = auth("forgot-password", Map.of("email", "missing-" + email), 200);
    assertEquals(unknown, auth("forgot-password", known, 200));
    String first = link();
    auth("forgot-password", known, 200);
    String replacement = UUID.randomUUID().toString();
    auth("reset-password", Map.of("token", first, "newPassword", replacement), 400);
    var reset = Map.of("token", link(), "newPassword", replacement);
    auth("reset-password", reset, 204);
    auth("reset-password", reset, 400);
    auth("refresh", refresh(login), 401);
    auth("login", credentials, 401);
    auth("login", Map.of("email", email, "password", replacement), 200);
    mvc.perform(get("/catalogo").session(session)).andExpect(redirectedUrl("/login?expirou"));
  }

  @Test
  void catalogLifecycleAndDependencies() throws Exception {
    long id = signup();
    db.update("UPDATE users SET role_id=(SELECT id FROM roles WHERE name='ADMIN') WHERE id=?", id);
    String bearer = access(auth("login", credentials, 200));
    String artists = ADMIN + "artists", albums = ADMIN + "albums";
    var artist = Map.of("name", "Lia");
    long aid =
        request(post(artists).header("Authorization", bearer), artist, 201).get("id").asLong();
    String a = artists + "/" + aid;
    var album = Map.of("title", "Primeiro disco", "artistId", aid);
    long bid = request(post(albums).header("Authorization", bearer), album, 201).get("id").asLong();
    String b = albums + "/" + bid;
    for (String path :
        List.of(artists, albums, a, b, "/api/v1/artists/" + aid, "/api/v1/albums/" + bid))
      request(get(path).header("Authorization", bearer), null, 200);
    request(put(a).header("Authorization", bearer), Map.of("name", "Lua"), 200);
    request(put(b).header("Authorization", bearer), Map.of("title", "Novo", "artistId", aid), 200);
    request(delete(a).header("Authorization", bearer), null, 409);
    db.update(
        "INSERT INTO tracks(title,artist_id,album_id,duration_seconds,file_path) VALUES"
            + " ('Ensaio',?,?,120,'private/sample')",
        aid,
        bid);
    long track = db.queryForObject("SELECT id FROM tracks WHERE album_id=?", Long.class, bid);
    var song = request(get(TRACKS + "/" + track).header("Authorization", bearer), null, 200);
    assertEquals("Lua", song.at("/artist/name").asText());
    assertEquals("Novo", song.at("/album/title").asText());
    assertFalse(song.has("filePath"));
    assertFalse(song.toString().contains("private/sample"));
    request(delete(b).header("Authorization", bearer), null, 409);
    db.update("DELETE FROM tracks WHERE id=?", track);
    request(delete(b).header("Authorization", bearer), null, 204);
    request(delete(a).header("Authorization", bearer), null, 204);
    request(get(a).header("Authorization", bearer), null, 404);
  }

  @Test
  void expiredLinksAndRefreshAreRejected() throws Exception {
    long id = signup();
    var login = auth("login", credentials, 200);
    db.update(
        "UPDATE refresh_tokens SET expires_at=UTC_TIMESTAMP()-INTERVAL 1 DAY WHERE user_id=?", id);
    auth("refresh", refresh(login), 401);
    auth("forgot-password", Map.of("email", email), 200);
    db.update(
        "UPDATE verification_tokens SET expires_at=UTC_TIMESTAMP()-INTERVAL 1 DAY WHERE user_id=?",
        id);
    auth("reset-password", Map.of("token", link(), "newPassword", password), 400);
  }

  @Test
  void publicSignupRejectsRoleAndWeakPassword() throws Exception {
    auth(
        "register",
        Map.of("email", email, "name", "Teste", "password", password, "role", "ADMIN"),
        400);
    auth("register", Map.of("email", email, "name", "Teste", "password", "curta"), 400);
    auth("register", Map.of("email", email, "name", "Teste", "password", "á".repeat(37)), 400);
    verifyNoInteractions(mail);
  }

  @Test
  void privateMediaRequiresLoginAndSupportsByteRanges() throws Exception {
    signup();
    String token = access(auth("login", credentials, 200));
    String name = "Teste de mídia " + UUID.randomUUID();
    db.update("INSERT INTO artists(name) VALUES (?)", name);
    long artist = db.queryForObject("SELECT id FROM artists WHERE name=?", Long.class, name);
    db.update(
        "INSERT INTO tracks(title,artist_id,duration_seconds,file_path) VALUES (?,?,20,?)",
        "Amostra", artist, "privado/teste");
    long id = db.queryForObject("SELECT id FROM tracks WHERE artist_id=?", Long.class, artist);
    Path dir = Files.createDirectory(storage.resolve(Long.toString(id)));
    Files.writeString(dir.resolve("clipe.mp4"), "0123456789");
    String api = TRACKS + "/" + id + "/media/";
    String clip = api + "video";
    mvc.perform(get("/social/faixas/" + id + "/midia/video"))
        .andExpect(redirectedUrlPattern("**/login"));
    mvc.perform(get(clip)).andExpect(status().isUnauthorized());
    mvc.perform(get(clip).header("Authorization", token).header("Range", "bytes=2-5"))
        .andExpect(status().isPartialContent())
        .andExpect(header().string("Content-Range", "bytes 2-5/10"))
        .andExpect(content().contentType("video/mp4"))
        .andExpect(content().string("2345"));
    mvc.perform(get(clip).header("Authorization", token).header("Range", "bytes=25-"))
        .andExpect(status().isRequestedRangeNotSatisfiable());
    mvc.perform(get(api + "lyrics").header("Authorization", token))
        .andExpect(status().isNotFound());
    db.update("DELETE FROM tracks WHERE id=?", id);
    mvc.perform(get(clip).header("Authorization", token)).andExpect(status().isNotFound());
    db.update("DELETE FROM artists WHERE id=?", artist);
  }

  @Test
  void searchFindsAccentsAndPaginatesWithoutExposingPaths() throws Exception {
    signup();
    String token = access(auth("login", credentials, 200));
    String api = "/api/v1/search";
    String name = "Céu " + UUID.randomUUID();
    db.update("INSERT INTO artists(name) VALUES (?)", name);
    long artist = db.queryForObject("SELECT id FROM artists WHERE name=?", Long.class, name);
    for (int i = 0; i < 21; i++)
      db.update("INSERT INTO tracks(title,artist_id,duration_seconds,file_path) VALUES (?,?,20,?)",
          "Ensaio", artist, "private/" + i);
    request(get(api).param("q", name), null, 401);
    request(get(api).param("q", name).param("page", "-1").header("Authorization", token), null, 400);
    var first = request(get(api).param("q", "  " + name.replace("é", "e") + "  ")
        .header("Authorization", token), null, 200);
    var last = request(get(api).param("q", name).param("page", "1")
        .header("Authorization", token), null, 200);
    assertTrue(first.get("more").asBoolean());
    assertEquals(20, first.get("items").size());
    assertEquals(1, last.get("items").size());
    assertFalse(last.get("more").asBoolean());
    assertTrue(first.at("/items/19/id").asLong() < last.at("/items/0/id").asLong());
    assertFalse(first.toString().contains("private/"));
    db.update("DELETE FROM tracks WHERE artist_id=?", artist);
    db.update("DELETE FROM artists WHERE id=?", artist);
  }

  @Test
  void collectionsArePrivateOrderedAndRevisionChecked() throws Exception {
    signup();
    String token = access(auth("login", credentials, 200));
    var other = Map.of("email", "other-" + email, "password", password);
    auth("register", Map.of("email", other.get("email"), "name", "Outra", "password", password), 201);
    auth("verify-email", Map.of("token", link()), 204);
    String guest = access(auth("login", other, 200));
    String api = "/api/v1/library";
    var form = Map.of("name", "Noite", "description", "Teste", "color", "#abcd01");
    request(get(api), null, 401);
    mvc.perform(post("/social/biblioteca/lists")).andExpect(status().isForbidden());
    long id = request(post(api + "/lists").header("Authorization", token), form, 200).asLong();
    String list = api + "/lists/" + id;
    request(get(list).header("Authorization", guest), null, 404);
    request(post(list).header("Authorization", guest), form, 404);
    request(post(list + "/delete?revision=0").header("Authorization", guest), null, 404);
    db.update("INSERT INTO artists(name) VALUES (?)", email);
    long artist = db.queryForObject("SELECT id FROM artists WHERE name=?", Long.class, email);
    db.update("INSERT INTO tracks(title,artist_id,duration_seconds,file_path) VALUES"
        + " ('Sol',?,22,'demo/0'),('Lua',?,22,'demo/1')", artist, artist);
    var ids = db.queryForList("SELECT id FROM tracks WHERE artist_id=? ORDER BY id", Long.class, artist);
    String edit = list + "/tracks";
    Collections.reverse(ids);
    var order = Map.of("tracks", ids, "revision", 0);
    request(post(edit).header("Authorization", guest), order, 404);
    request(post(edit).header("Authorization", token), Map.of("tracks", List.of(ids.get(0),ids.get(0))),400);
    request(post(edit).header("Authorization", token), order, 200);
    request(post(edit).header("Authorization", token), order, 409);
    assertEquals(ids.get(0), request(get(list).header("Authorization", token), null, 200).at("/0/id").asLong());
    String heart = api + "/likes/" + ids.get(1);
    for (int i=0; i<2; i++)
      request(post(heart).header("Authorization", token), Map.of("liked", true), 200);
    assertEquals(1, request(get(api).header("Authorization", token), null, 200).get("likes").size());
    assertEquals(0, request(get(api).header("Authorization", guest), null, 200).get("likes").size());
    db.update("DELETE FROM tracks WHERE id=?", ids.get(1));
    assertEquals(1, request(get(list).header("Authorization", token), null, 200).size());
    assertEquals(0, request(get(api).header("Authorization", token), null, 200).get("likes").size());
    request(post(list + "/delete?revision=1").header("Authorization", token), null, 200);
    request(get(list).header("Authorization", token), null, 404);
    db.update("DELETE FROM tracks WHERE artist_id=?", artist);
    db.update("DELETE FROM artists WHERE id=?", artist);
  }
}
