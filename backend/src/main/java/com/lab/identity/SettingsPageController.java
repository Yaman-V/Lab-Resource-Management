package com.lab.identity;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/settings")
class SettingsPageController {
    private final SettingsService settingsService;

    SettingsPageController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    String settings(Model model) {
        BookingSettings settings = settingsService.current();
        model.addAttribute("slotMinutes", settings.slotMinutes());
        model.addAttribute("maxBookingHours", settings.maxBookingHours());
        model.addAttribute("sameDayOnly", settings.sameDayOnly());
        return "identity/settings";
    }

    @PostMapping
    String save(@Valid @ModelAttribute("request") BookingSettings request, BindingResult errors,
                RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            redirect.addFlashAttribute("error", PageErrors.text(errors));
        } else {
            settingsService.update(request);
            redirect.addFlashAttribute("saved", "The settings were saved.");
        }
        return "redirect:/admin/settings";
    }
}
