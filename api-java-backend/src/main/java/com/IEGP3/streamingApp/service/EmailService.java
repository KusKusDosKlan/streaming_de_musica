package com.IEGP3.streamingApp.service;

import jakarta.mail.MessagingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.*;
import org.springframework.mail.javamail.*;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class EmailService {
  private final JavaMailSender sender;
  private final String base, from;

  public EmailService(
      JavaMailSender sender,
      @Value("${app.public-base-url}") String base,
      @Value("${MAIL_FROM:conta@streaming.test}") String from) {
    this.sender = sender;
    this.base = base.replaceAll("/+$", "");
    this.from = from;
  }

  public void send(String email, String token, boolean reset) {
    String link = base + (reset ? "/redefinir-senha" : "/confirmar-email") + "?token=" + token;
    deliver(email, reset, link, false);
  }

  public void sendCode(String email, String code, boolean reset) {
    deliver(email, reset, code, true);
  }

  private void deliver(String email, boolean reset, String value, boolean code) {
    String subject = reset ? "Redefina sua senha" : "Confirme seu e-mail";
    String action = reset ? "criar uma nova senha" : "ativar sua conta";
    String lead =
        code
            ? "Digite este código na mesma janela em que você pediu para " + action + "."
            : "Abra o link abaixo para " + action + ".";
    String validity =
        code
            ? "O código vale por 10 minutos e só pode ser usado uma vez."
            : "O link expira em " + (reset ? "30 minutos." : "24 horas.");
    String note =
        "Não compartilhe "
            + (code ? "este código" : "este link")
            + ". Se você não fez esse pedido, ignore a mensagem.";
    String content =
        code
            ? "<p style='font:700 36px monospace;letter-spacing:6px;color:#ffbd91;margin:28px 0'>"
                + value
                + "</p>"
            : "<p style='margin:30px 0'><a style='color:#170f13;background:#ffbd91;padding:14px"
                  + " 22px;border-radius:24px' href='"
                + HtmlUtils.htmlEscape(value)
                + "'>"
                + subject
                + "</a></p>";
    String html =
        """
<!doctype html><html lang="pt-BR"><body style="margin:0;background:#100d0f">
<table role="presentation" width="100%%" style="max-width:540px;margin:auto;text-align:center;color:#fff3e7;background:#21181c;font:16px/1.6 Arial,sans-serif">
<tr><td style="background:#821534;padding:24px"><img src="cid:disco" width="84" height="84" alt="Disco de vinil"></td></tr>
<tr><td style="padding:18px 30px"><h1 style="font-size:26px">%s</h1><p>%s</p>%s<p>%s</p></td></tr>
<tr><td style="border-top:1px solid #60454a;color:#e1cdca;font-size:14px;padding:20px 30px">%s</td></tr>
</table></body></html>
"""
            .formatted(subject, lead, content, validity, note);
    try {
      var message = sender.createMimeMessage();
      var helper =
          new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_RELATED, "UTF-8");
      helper.setFrom(from);
      helper.setTo(email);
      helper.setSubject(subject);
      helper.setText(String.join("\n\n", lead, value, validity, note), html);
      helper.addInline("disco", new ClassPathResource("disco-email.png"), "image/png");
      sender.send(message);
    } catch (MailException | MessagingException ex) {
      throw new Problem(
          503, "MAIL_UNAVAILABLE", "Não foi possível enviar o e-mail agora. Tente novamente.");
    }
  }
}
