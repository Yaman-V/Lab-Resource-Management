package com.lab.reservations;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the reservation JSP pages; the data comes from the JSON API. */
@Controller
class ReservationPageController {

    @GetMapping("/reservations/new")
    String book() {
        return "reservations/book";
    }

    @GetMapping("/reservations")
    String mine() {
        return "reservations/mine";
    }

    @GetMapping("/reservations/{id:\\d+}")
    String detail() {
        return "reservations/detail";
    }

    @GetMapping("/lab/reservations")
    String lab() {
        return "reservations/lab";
    }
}
