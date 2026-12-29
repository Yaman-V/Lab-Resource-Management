package com.lab.reservations;

import com.lab.resources.Resource;

/** One choice in the booking form. */
public class BookableResource {
    private final Long id;
    private final String label;

    BookableResource(Resource resource) {
        this.id = resource.getId();
        this.label = resource.getName() + " (" + resource.getOpenTime() + " to " + resource.getCloseTime() + ")";
    }

    public Long getId() { return id; }
    public String getLabel() { return label; }
}
