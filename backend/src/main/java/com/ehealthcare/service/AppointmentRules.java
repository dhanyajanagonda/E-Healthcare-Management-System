package com.ehealthcare.service;

import com.ehealthcare.entity.Appointment;
import com.ehealthcare.entity.Subscription;
import com.ehealthcare.repository.SlotRepository;
import com.ehealthcare.repository.SubscriptionRepository;
import com.ehealthcare.util.Req;
import org.springframework.stereotype.Component;

/** Rules shared by patient, doctor and admin. Call these only from inside a @Transactional method. */
@Component
public class AppointmentRules {

    private final SlotRepository slots;
    private final SubscriptionRepository subs;

    public AppointmentRules(SlotRepository slots, SubscriptionRepository subs) {
        this.slots = slots;
        this.subs = subs;
    }

    /** Cancels: frees the slot and gives the consultation back to the patient's plan. */
    public void release(Appointment a) {
        a.setStatus(Appointment.CANCELLED);
        slots.findById(a.getSlotId()).ifPresent(s -> s.setBooked(false));
        Subscription latest = null;
        for (Subscription s : subs.findByPatientId(a.getPatientId())) {
            if ("ACTIVE".equals(s.getStatus()) && (latest == null || s.getId() > latest.getId())) {
                latest = s;
            }
        }
        if (latest != null) {
            latest.setRemaining(Math.min(latest.getTotalConsultations(), latest.getRemaining() + 1));
        }
    }

    /** BOOKED -> CONFIRMED / COMPLETED / CANCELLED, CONFIRMED -> COMPLETED / CANCELLED. Nothing else. */
    public void changeStatus(Appointment a, String status) {
        String from = a.getStatus();
        boolean ok = false;
        if (status != null) {
            if (Appointment.BOOKED.equals(from)) {
                ok = status.equals(Appointment.CONFIRMED) || status.equals(Appointment.COMPLETED)
                        || status.equals(Appointment.CANCELLED);
            } else if (Appointment.CONFIRMED.equals(from)) {
                ok = status.equals(Appointment.COMPLETED) || status.equals(Appointment.CANCELLED);
            }
        }
        if (!ok) {
            throw Req.bad("Cannot change status from " + from + " to " + status);
        }
        if (Appointment.CANCELLED.equals(status)) {
            release(a);
        } else {
            a.setStatus(status);
        }
    }
}
