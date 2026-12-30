package com.lab.reservations;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The admin page: approve, reject, complete and cancel with plain HTML forms. */
@Controller
@RequestMapping("/lab/reservations")
@PreAuthorize("hasAnyRole('LAB_ADMIN', 'SYSTEM_ADMIN')")
public class LabReservationPageController {
    private static final String BACK = "redirect:/lab/reservations";

    private final LabReservationsController listing;
    private final ReservationDecisionService decisions;
    private final ReservationCompletionService completions;
    private final ReservationCancelService cancellations;

    public LabReservationPageController(LabReservationsController listing, ReservationDecisionService decisions,
                                        ReservationCompletionService completions,
                                        ReservationCancelService cancellations) {
        this.listing = listing;
        this.decisions = decisions;
        this.completions = completions;
        this.cancellations = cancellations;
    }

    @GetMapping
    public String list(Authentication auth, Model model) {
        model.addAttribute("reservations", listing.list(auth).stream()
                .map(i -> new ReservationRow(i.id(), i.resourceName(), i.userName(), i.startTime(), i.endTime(),
                        i.purpose(), i.status(), null))
                .toList());
        return "reservations/lab";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, Authentication auth) {
        decisions.approve(id, auth.getName());
        return BACK;
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, @RequestParam String reason, Authentication auth,
                         RedirectAttributes redirect) {
        if (reason.isBlank()) {
            redirect.addFlashAttribute("error", "A rejection reason is required");
        } else {
            decisions.reject(id, auth.getName(), reason.trim());
        }
        return BACK;
    }

    @PostMapping("/{id}/complete")
    public String complete(@PathVariable Long id, Authentication auth) {
        completions.completeByAdmin(id, auth.getName());
        return BACK;
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication auth) {
        cancellations.cancel(id, auth.getName());
        return BACK;
    }

    @ExceptionHandler(ReservationConflictException.class)
    String refused(ReservationConflictException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", ex.getMessage());
        return BACK;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    String overlap(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "Another approved reservation overlaps this time");
        return BACK;
    }
}
