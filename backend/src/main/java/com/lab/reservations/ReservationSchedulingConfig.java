package com.lab.reservations;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled for the automatic completion job. */
@Configuration
@EnableScheduling
public class ReservationSchedulingConfig {}
