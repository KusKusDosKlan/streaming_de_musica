package com.IEGP3.streamingApp.controller.web;

import com.IEGP3.streamingApp.config.SecurityConfig.Listener;
import com.IEGP3.streamingApp.dto.Account;
import com.IEGP3.streamingApp.repository.UserRepository;
import com.IEGP3.streamingApp.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class PlayerController {
  private final TrackService catalog;
  private final AccountService accounts;
  private final UserRepository users;

  public PlayerController(TrackService catalog, AccountService accounts, UserRepository users) {
    this.catalog = catalog;
    this.accounts = accounts;
    this.users = users;
  }

  @GetMapping("/")
  public String home(@AuthenticationPrincipal Listener visitor) {
    return visitor == null ? "redirect:/login" : "redirect:/catalogo";
  }

  @GetMapping({"/login", "/cadastro", "/recuperar", "/confirmar-email", "/redefinir-senha"})
  public String auth(jakarta.servlet.http.HttpServletRequest request, Model model) {
    String screen = request.getServletPath().substring(1);
    model.addAttribute("screen", screen);
    if ("redefinir-senha".equals(screen))
      model.addAttribute("confirmedCode", request.getSession().getAttribute("resetGrant") != null);
    return "auth";
  }

  @PostMapping("/cadastro")
  public String register(
      @Valid @ModelAttribute Account.Register form,
      BindingResult result,
      HttpServletRequest request) {
    if (result.hasErrors() || form.handle() == null)
      throw Problem.validation(
          "Confira os dados. Use de 3 a 30 letras, números, pontos ou _ no usuário. Comece com uma"
              + " letra.");
    String challenge = accounts.registerWeb(form, request.getRemoteAddr());
    return pending(request.getSession(), form.email(), false, challenge);
  }

  @PostMapping("/confirmar-email")
  public String verify(@RequestParam String token) {
    accounts.verify(token);
    return "redirect:/login?confirmado";
  }

  @PostMapping("/recuperar")
  public String forgot(
      @Valid @ModelAttribute Account.Forgot form,
      BindingResult result,
      HttpServletRequest request) {
    if (result.hasErrors()) throw Problem.validation("Confira o e-mail.");
    String challenge = accounts.requestCode(form.email(), true, request.getRemoteAddr());
    return pending(request.getSession(), form.email(), true, challenge);
  }

  private record Challenge(String email, boolean reset, String id, long resendAfter)
      implements java.io.Serializable {}

  private String pending(HttpSession session, String email, boolean reset, String id) {
    session.removeAttribute("resetGrant");
    session.setAttribute(
        "challenge", new Challenge(email, reset, id, System.currentTimeMillis() + 60000));
    return "redirect:/codigo";
  }

  @GetMapping("/codigo")
  public String codePage(HttpSession session, Model model) {
    var flow = (Challenge) session.getAttribute("challenge");
    if (flow == null) return "redirect:/login";
    model.addAttribute("screen", "codigo");
    model.addAttribute("destination", flow.email());
    model.addAttribute("recovery", flow.reset());
    model.addAttribute(
        "seconds", Math.max(0, (flow.resendAfter() - System.currentTimeMillis() + 999) / 1000));
    return "auth";
  }

  @PostMapping("/codigo")
  public String code(@RequestParam String code, HttpSession session, Model model) {
    var flow = (Challenge) session.getAttribute("challenge");
    if (flow == null) return "redirect:/login";
    if (!accounts.checkCode(flow.id(), code.strip(), flow.reset())) {
      model.addAttribute(
          "problem",
          "Código incorreto, expirado ou já utilizado. Confira o último e-mail ou peça outro"
              + " código.");
      return codePage(session, model);
    }
    session.removeAttribute("challenge");
    if (!flow.reset()) return "redirect:/login?confirmado";
    session.setAttribute("resetGrant", flow.id());
    return "redirect:/redefinir-senha";
  }

  @PostMapping("/codigo/novo")
  public String resend(HttpServletRequest request, Model model) {
    var session = request.getSession();
    var flow = (Challenge) session.getAttribute("challenge");
    if (flow == null) return "redirect:/login";
    try {
      if (flow.resendAfter() > System.currentTimeMillis())
        throw Problem.validation("Aguarde a contagem para reenviar.");
      String id = accounts.requestCode(flow.email(), flow.reset(), request.getRemoteAddr());
      pending(session, flow.email(), flow.reset(), id);
      return "redirect:/codigo?novo";
    } catch (Problem e) {
      model.addAttribute("problem", e.getMessage());
      return codePage(session, model);
    }
  }

  @PostMapping("/redefinir-senha")
  public String reset(
      @RequestParam(defaultValue = "") String token,
      @RequestParam String password,
      HttpSession session) {
    String grant = (String) session.getAttribute("resetGrant");
    accounts.reset(token.isBlank() && grant != null ? grant : token, password);
    session.removeAttribute("resetGrant");
    return "redirect:/login?redefinida";
  }

  @ExceptionHandler(Problem.class)
  String formError(Problem error, jakarta.servlet.http.HttpServletRequest request, Model model) {
    model.addAttribute("problem", error.getMessage());
    return auth(request, model);
  }

  @GetMapping("/catalogo")
  public String index(
      @AuthenticationPrincipal Listener visitor,
      Model model,
      @RequestParam(defaultValue = "0") int page) {
    var user = users.findById(visitor.id()).orElseThrow();
    model.addAttribute("listener", Account.View.of(user));
    model.addAttribute("handle", user.getHandle());
    model.addAttribute("bio", user.getBio());
    var results = catalog.tracks(Math.max(0, page), 20, "id,asc");
    model.addAttribute("catalog", results);
    model.addAttribute("previews", catalog.previews(results));
    model.addAttribute("artwork", catalog.artwork(results));
    return "index";
  }
}
