package com.IEGP3.streamingApp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
  private final JavaMailSender sender;
  private final String base, from;

  public EmailService(
      JavaMailSender sender,
      @Value("${app.public-base-url}") String base,
      @Value("${MAIL_FROM:conta@vinil.test}") String from) {
    this.sender = sender;
    this.base = base.replaceAll("/+$", "");
    this.from = from;
  }

  public void send(String email, String token, boolean reset) {
    var message = new SimpleMailMessage();
    message.setFrom(from);
    message.setTo(email);
    message.setSubject(reset ? "Vinil | Redefina sua senha" : "Vinil | Confirme seu e-mail");
    String path = reset ? "/redefinir-senha" : "/confirmar-email";
    message.setText(
        "Abra o link e confirme a operação em até "
            + (reset ? "30 minutos" : "24 horas")
            + ".\n\n"
            + base
            + path
            + "?token="
            + token
            + "\n\nSe você não pediu isso, ignore a mensagem.");
    try {
      sender.send(message);
    } catch (MailException ex) {
      throw new Problem(
          503, "MAIL_UNAVAILABLE", "Falha ao enviar o e-mail. Confira o SMTP e tente novamente.");
    }
  }
}
