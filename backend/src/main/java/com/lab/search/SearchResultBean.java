package com.lab.search;

import com.lab.resources.ResourceSummaryResponse;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.util.StringUtils;

/** One row of the search results, in the words the page shows. */
public class SearchResultBean {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Long id;
    private final String name;
    private final String type;
    private final String department;
    private final String location;
    private final Integer capacity;
    private final String hours;
    private final String status;

    SearchResultBean(ResourceSummaryResponse resource, String department) {
        this.id = resource.id();
        this.name = resource.name();
        this.type = label(resource.type());
        this.department = department;
        this.location = resource.location();
        this.capacity = resource.capacity();
        this.hours = resource.openTime().format(TIME) + "-" + resource.closeTime().format(TIME);
        this.status = label(resource.status());
    }

    /** MEETING_ROOM becomes "Meeting room". */
    private static String label(Enum<?> value) {
        return StringUtils.capitalize(value.name().toLowerCase(Locale.ROOT).replace('_', ' '));
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public String getDepartment() { return department; }
    public String getLocation() { return location; }
    public Integer getCapacity() { return capacity; }
    public String getHours() { return hours; }
    public String getStatus() { return status; }
}
