package com.lab.identity;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
class UserPageController {
    private static final String BACK_TO_LIST = "redirect:/admin/users";

    private final UserManagementService userManagementService;

    UserPageController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    String users(Model model) {
        model.addAttribute("users", userManagementService.listUsers().stream().map(UserBean::new).toList());
        model.addAttribute("roles", Role.values());
        return "identity/users";
    }

    @PostMapping("/{id}/block")
    String block(Authentication authentication, @PathVariable Long id) {
        userManagementService.block(authentication, id);
        return BACK_TO_LIST;
    }

    @PostMapping("/{id}/unblock")
    String unblock(Authentication authentication, @PathVariable Long id) {
        userManagementService.unblock(authentication, id);
        return BACK_TO_LIST;
    }

    @PostMapping("/{id}/role")
    String changeRole(Authentication authentication, @PathVariable Long id, @Valid RoleRequest request) {
        userManagementService.changeRole(authentication, id, request);
        return BACK_TO_LIST;
    }

    @PostMapping("/{id}/delete")
    String delete(Authentication authentication, @PathVariable Long id) {
        userManagementService.delete(authentication, id);
        return BACK_TO_LIST;
    }

    @ExceptionHandler
    String refused(IdentityException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", ex.getMessage());
        return BACK_TO_LIST;
    }

    @ExceptionHandler
    String invalid(BindException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", PageErrors.text(ex));
        return BACK_TO_LIST;
    }
}
