package com.lab.identity;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** request.login and request.logout are carried out by Spring Security, with the same rules as the API login. */
@Controller
class LoginPageController {

    @GetMapping("/login")
    String login() {
        return "identity/login";
    }

    @PostMapping("/login")
    String login(@RequestParam String email, @RequestParam String password, HttpServletRequest request, Model model)
            throws ServletException {
        if (request.getRemoteUser() != null) {
            request.logout(); // request.login refuses to replace an account that is still logged in
        }
        try {
            request.login(email, password);
        } catch (ServletException ex) {
            model.addAttribute("error", "Wrong email or password, or the account is blocked.");
            return "identity/login";
        }
        request.changeSessionId(); // a session id known before login must not stay valid after it
        return "redirect:/";
    }

    @PostMapping("/logout")
    String logout(HttpServletRequest request) throws ServletException {
        request.logout();
        return "redirect:/login";
    }
}
