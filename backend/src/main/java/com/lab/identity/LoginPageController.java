package com.lab.identity;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Logout is in SecurityConfig. */
@Controller
class LoginPageController {

    @GetMapping("/login")
    String login() {
        return "identity/login";
    }

    @PostMapping("/login")
    String login(@RequestParam String email, @RequestParam String password, HttpServletRequest request, Model model) {
        try {
            PageLogin.login(request, email, password);
        } catch (ServletException ex) {
            model.addAttribute("error", "Wrong email or password, or the account is blocked.");
            return "identity/login";
        }
        return "redirect:/";
    }
}
