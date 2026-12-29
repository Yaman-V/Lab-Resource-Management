package com.lab.identity;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class ProfilePageController {
    private final ProfileService profileService;

    ProfilePageController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/profile")
    String profile(Authentication authentication, Model model) {
        ProfileBean profile = new ProfileBean(profileService.getProfile(authentication));
        model.addAttribute("profile", profile);
        model.addAttribute("fullName", profile.getFullName());
        return "identity/profile";
    }

    @PostMapping("/profile")
    String save(Authentication authentication, @Valid @ModelAttribute("form") ProfileForm form, BindingResult errors,
                Model model, RedirectAttributes redirect) {
        if (form.hasOnlyOnePassword()) {
            errors.reject("password", "Fill in both password fields to change your password");
        }
        if (errors.hasErrors()) {
            return showError(authentication, form, PageErrors.text(errors), model);
        }
        try {
            profileService.updateProfile(authentication, form.toRequest());
        } catch (IdentityException ex) {
            return showError(authentication, form, ex.getMessage(), model);
        }
        redirect.addFlashAttribute("saved", "Your profile was saved.");
        return "redirect:/profile";
    }

    private String showError(Authentication authentication, ProfileForm form, String error, Model model) {
        String view = profile(authentication, model);
        model.addAttribute("fullName", form.getFullName());
        model.addAttribute("error", error);
        return view;
    }
}
