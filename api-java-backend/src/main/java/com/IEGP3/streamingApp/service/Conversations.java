package com.IEGP3.streamingApp.service;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class Conversations {
  private final JdbcTemplate db;

  public Conversations(JdbcTemplate db) {
    this.db = db;
  }

  private static final String PEOPLE = "SELECT u.id,u.name,u.handle FROM users u ";

  public List<Map<String, Object>> contacts(long me) {
    return db.queryForList(
        PEOPLE + "JOIN contacts c ON c.contact_id=u.id WHERE c.owner_id=? ORDER BY u.name", me);
  }

  public void add(long me, String query) {
    String term = query.strip().replaceFirst("^[@#]", "");
    boolean numeric = term.matches("[0-9]{1,18}");
    if (term.isEmpty() || term.length() > 120)
      throw Problem.validation("Informe o ID ou o usuário.");
    var matches =
        db.queryForList(
            "SELECT id FROM users WHERE email_verified_at IS NOT NULL AND "
                + (numeric ? "id=?" : "handle=?")
                + " LIMIT 1",
            Long.class,
            term);
    if (matches.isEmpty() && !numeric && !query.strip().startsWith("@"))
      matches =
          db.queryForList(
              "SELECT id FROM users WHERE email_verified_at IS NOT NULL AND name=? LIMIT 2",
              Long.class,
              term);
    if (matches.isEmpty()) throw Problem.validation("Nenhuma conta verificada encontrada.");
    if (matches.size() > 1)
      throw Problem.validation("Há mais de uma pessoa com esse nome. Use o ID ou @usuário.");
    long other = matches.get(0);
    if (other == me) throw Problem.validation("Escolha outra pessoa.");
    db.update(
        "INSERT INTO contacts(owner_id,contact_id) VALUES(?,?) ON DUPLICATE KEY UPDATE"
            + " contact_id=contact_id",
        me,
        other);
  }

  public List<Map<String, Object>> rooms(long me) {
    return db.queryForList(
        """
        SELECT c.id, COALESCE(c.title,(SELECT u.name FROM members m JOIN users u ON u.id=m.user_id
          WHERE m.room_id=c.id AND m.user_id<>? LIMIT 1)) AS title
        FROM conversations c JOIN members mine ON c.id=mine.room_id WHERE mine.user_id=?
        ORDER BY COALESCE((SELECT MAX(id) FROM messages WHERE room_id=c.id),0) DESC,c.id DESC
        """,
        me,
        me);
  }

  public long open(long me, List<Long> people, String title) {
    var others = new LinkedHashSet<>(people);
    if (others.isEmpty() || others.size() > 20 || others.contains(me))
      throw Problem.validation("Selecione de 1 a 20 contatos.");
    for (Long id : others)
      if (id == null
          || db.queryForObject(
                  "SELECT COUNT(*) FROM contacts WHERE owner_id=? AND contact_id=?",
                  Integer.class,
                  me,
                  id)
              != 1) throw Problem.validation("Use apenas seus contatos.");
    String key = null;
    if (others.size() == 1) {
      long id = others.iterator().next();
      key = Math.min(id, me) + ":" + Math.max(id, me);
      title = null;
    } else if (title == null || title.isBlank() || title.length() > 80)
      throw Problem.validation("Dê um nome ao grupo.");
    // LAST_INSERT_ID é específico da conexão desta transação, inclusive na reabertura da conversa.
    db.update(
        "INSERT INTO conversations(title,direct_key) VALUES (?,?) ON DUPLICATE KEY UPDATE"
            + " id=LAST_INSERT_ID(id)",
        title,
        key);
    long room = db.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    others.add(me);
    for (long id : others)
      db.update(
          "INSERT INTO members(room_id,user_id) VALUES (?,?) ON DUPLICATE KEY UPDATE"
              + " user_id=user_id",
          room,
          id);
    return room;
  }

  public void authorize(long me, long room) {
    if (db.queryForObject(
            "SELECT COUNT(*) FROM members WHERE room_id=? AND user_id=?", Integer.class, room, me)
        != 1) throw new Problem(403, "FORBIDDEN", "Você não participa desta conversa.");
  }

  public List<Map<String, Object>> history(long me, long room) {
    authorize(me, room);
    return db.queryForList(
        """
        SELECT m.id, m.sender_id AS sender, u.name, m.body, m.track_id AS track
        FROM messages m JOIN users u ON u.id=m.sender_id WHERE m.room_id=?
        ORDER BY m.id DESC LIMIT 80
        """,
        room);
  }

  public void send(long me, long room, String body, Long track) {
    authorize(me, room);
    if (body == null || body.length() > 1500 || body.isBlank() && track == null)
      throw Problem.validation("Escreva uma mensagem.");
    if (track != null
        && db.queryForObject("SELECT COUNT(*) FROM tracks WHERE id=?", Integer.class, track) != 1)
      throw Problem.validation("Faixa indisponível.");
    db.update(
        "INSERT INTO messages(room_id,sender_id,body,track_id) VALUES (?,?,?,?)",
        room,
        me,
        body.strip(),
        track);
  }
}
