package com.lab.reservations;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
public class MyReservationsController {
    private final MyReservationsService service;

    public MyReservationsController(MyReservationsService service) {
        this.service = service;
    }

    @GetMapping
    public List<MyReservationsService.Item> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @GetMapping("/{id}")
    public MyReservationsService.Detail detail(@PathVariable Long id, Authentication auth) {
        return service.detail(id, auth.getName());
    }
}
