package com.IEGP3.streamingApp.controller.web;

import com.IEGP3.streamingApp.config.SecurityConfig.Listener;
import com.IEGP3.streamingApp.dto.Account;
import com.IEGP3.streamingApp.repository.UserRepository;
import com.IEGP3.streamingApp.service.*;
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
    model.addAttribute("screen", request.getServletPath().substring(1));
    return "auth";
  }

  @PostMapping("/cadastro")
  public String register(@Valid @ModelAttribute Account.Register form, BindingResult result) {
    if (result.hasErrors() || form.handle() == null)
      throw Problem.validation(
          "Confira os dados. Use de 3 a 30 letras, números, pontos ou _ no usuário. Comece com uma"
              + " letra.");
    accounts.register(form);
    return "redirect:/login?confirme";
  }

  @PostMapping("/confirmar-email")
  public String verify(@RequestParam String token) {
    accounts.verify(token);
    return "redirect:/login?confirmado";
  }

  @PostMapping("/recuperar")
  public String forgot(@Valid @ModelAttribute Account.Forgot form, BindingResult result) {
    if (result.hasErrors()) throw Problem.validation("Confira o e-mail.");
    accounts.forgot(form.email());
    return "redirect:/login?enviado";
  }

  @PostMapping("/redefinir-senha")
  public String reset(@RequestParam String token, @RequestParam String password) {
    accounts.reset(token, password);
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
    return "index";
  }
}
