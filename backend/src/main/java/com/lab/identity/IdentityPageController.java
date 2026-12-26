package com.lab.identity;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class IdentityPageController {

    @GetMapping("/login")
    String login() {
        return "identity/login";
    }

    @GetMapping("/register")
    String register() {
        return "identity/register";
    }

    @GetMapping("/profile")
    String profile() {
        return "identity/profile";
    }

    @GetMapping("/admin/users")
    String users() {
        return "identity/users";
    }

    @GetMapping("/admin/faculties")
    String faculties() {
        return "identity/faculties";
    }

    @GetMapping("/admin/settings")
    String settings() {
        return "identity/settings";
    }
}
