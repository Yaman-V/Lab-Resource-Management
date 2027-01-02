package com.lab.reservations;

import com.lab.identity.Role;
import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.resources.ResourceNotFoundException;
import com.lab.resources.ResourceRepository;
import com.lab.resources.ResourceStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The reservation pages for students and faculty. Plain HTML forms, no JavaScript. */
@Controller
@RequestMapping("/reservations")
public class ReservationPageController {
    private final ReservationService bookings;
    private final MyReservationsService mine;
    private final ReservationCancelService cancellations;
    private final ResourceRepository resources;
    private final UserRepository users;
    private final ReservationSettings settings;

    public ReservationPageController(ReservationService bookings, MyReservationsService mine,
                                     ReservationCancelService cancellations, ResourceRepository resources,
                                     UserRepository users, ReservationSettings settings) {
        this.bookings = bookings;
        this.mine = mine;
        this.cancellations = cancellations;
        this.resources = resources;
        this.users = users;
        this.settings = settings;
    }

    @GetMapping("/new")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY')")
    public String form(Authentication auth, Model model) {
        return showForm(auth, model);
    }

    @PostMapping("/new")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY')")
    public String book(Authentication auth, @RequestParam Long resourceId,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime start,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                       @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime end,
                       @RequestParam String purpose, Model model, RedirectAttributes redirect) {
        if (purpose.isBlank() || purpose.length() > 500) {
            model.addAttribute("error", "Purpose must be between 1 and 500 characters");
            return showForm(auth, model);
        }
        LocalDate lastDay = endDate == null ? date : endDate; // left empty for a booking within one day
        try {
            ReservationResponse saved = bookings.submit(auth.getName(),
                    new ReservationRequest(resourceId, date.atTime(start), lastDay.atTime(end), purpose));
            redirect.addFlashAttribute("notice", "Request #" + saved.id() + " sent. It is waiting for approval.");
            return "redirect:/reservations";
        } catch (ReservationRequestException | ReservationConflictException | ResourceNotFoundException ex) {
            model.addAttribute("error", ex.getMessage());
            return showForm(auth, model);
        }
    }

    private String showForm(Authentication auth, Model model) {
        User user = users.findByEmail(auth.getName()).orElseThrow();
        model.addAttribute("resources", resources.findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus.INACTIVE)
                .stream()
                .filter(r -> r.getStatus() == ResourceStatus.AVAILABLE)
                .filter(r -> user.getRole() != Role.STUDENT || r.getDepartmentId().equals(user.getDepartmentId()))
                .map(BookableResource::new)
                .toList());
        // Every slot of the day; the availability check covers the resource's opening hours.
        int slotMinutes = settings.slotMinutes();
        List<String> times = IntStream.range(0, 24 * 60 / slotMinutes)
                .map(i -> i * slotMinutes)
                .mapToObj(minute -> String.format("%02d:%02d", minute / 60, minute % 60))
                .toList();
        model.addAttribute("times", times);
        model.addAttribute("sameDayOnly", settings.sameDayOnly());
        model.addAttribute("today", LocalDate.now().toString());
        return "reservations/book";
    }

    @GetMapping
    public String list(Authentication auth, Model model) {
        model.addAttribute("reservations", mine.list(auth.getName()).stream()
                .map(i -> new ReservationRow(i.id(), i.resourceName(), null, i.startTime(), i.endTime(),
                        i.purpose(), i.status(), i.rejectionReason()))
                .toList());
        return "reservations/mine";
    }

    @GetMapping("/{id:\\d+}")
    public String detail(@PathVariable Long id, Authentication auth, Model model) {
        MyReservationsService.Detail found = mine.detail(id, auth.getName());
        MyReservationsService.Item i = found.reservation();
        model.addAttribute("reservation", new ReservationRow(i.id(), i.resourceName(), null, i.startTime(),
                i.endTime(), i.purpose(), i.status(), i.rejectionReason()));
        model.addAttribute("history", found.history().stream().map(HistoryRow::new).toList());
        return "reservations/detail";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication auth) {
        cancellations.cancel(id, auth.getName());
        return "redirect:/reservations";
    }

    @ExceptionHandler(ReservationConflictException.class)
    String refused(ReservationConflictException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", ex.getMessage());
        return "redirect:/reservations";
    }
}
