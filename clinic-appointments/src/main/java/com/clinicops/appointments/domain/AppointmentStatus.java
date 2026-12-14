package com.clinicops.appointments.domain;

import java.util.EnumSet;
import java.util.Set;

public enum AppointmentStatus {
    BOOKED,
    CHECKED_IN,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_SHOW;

    public static final Set<AppointmentStatus> SLOT_HOLDING = EnumSet.of(
            BOOKED, CHECKED_IN, IN_PROGRESS
    );

    public boolean holdsSlot() {
        return SLOT_HOLDING.contains(this);
    }
}
