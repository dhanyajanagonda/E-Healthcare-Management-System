package com.ehealthcare.service;

import com.ehealthcare.entity.Appointment;
import com.ehealthcare.entity.Plan;
import com.ehealthcare.entity.Slot;
import com.ehealthcare.entity.Subscription;
import com.ehealthcare.entity.User;
import com.ehealthcare.repository.AppointmentRepository;
import com.ehealthcare.repository.PlanRepository;
import com.ehealthcare.repository.SlotRepository;
import com.ehealthcare.repository.SubscriptionRepository;
import com.ehealthcare.repository.UserRepository;
import com.ehealthcare.util.AppTime;
import com.ehealthcare.util.Req;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Everything a logged-in patient can do. */
@Service
public class PatientService {

    private final UserRepository users;
    private final PlanRepository plans;
    private final SlotRepository slots;
    private final AppointmentRepository appts;
    private final SubscriptionRepository subs;
    private final AppointmentRules rules;
    private final ApptViews apptViews;
    private final AppTime time;
    private final int cancelBeforeHours;

    public PatientService(UserRepository users, PlanRepository plans, SlotRepository slots,
                          AppointmentRepository appts, SubscriptionRepository subs, AppointmentRules rules,
                          ApptViews apptViews, AppTime time,
                          @Value("${app.cancel-before-hours:2}") int cancelBeforeHours) {
        this.users = users;
        this.plans = plans;
        this.slots = slots;
        this.appts = appts;
        this.subs = subs;
        this.rules = rules;
        this.apptViews = apptViews;
        this.time = time;
        this.cancelBeforeHours = cancelBeforeHours;
    }

    // ---------- profile ----------

    @Transactional
    public Map<String, Object> updateProfile(User me, Map<String, Object> b) {
        me.setName(Req.required(b, "name", "Name", 100));
        if (b.containsKey("phone")) {
            me.setPhone(Req.phone(b, "phone"));
        }
        if (b.containsKey("gender")) {
            me.setGender(Req.gender(b, "gender"));
        }
        if (b.containsKey("dob")) {
            me.setDob(Req.dob(b, "dob"));
        }
        if (b.containsKey("address")) {
            me.setAddress(Req.optional(b, "address", "Address", 255));
        }
        if (b.containsKey("bloodGroup")) {
            me.setBloodGroup(Req.optional(b, "bloodGroup", "Blood group", 5));
        }
        return Views.user(users.save(me));
    }

    // ---------- subscription ----------

    /** The patient's latest subscription, or null if they never had one. */
    public Map<String, Object> currentSubscription(User me) {
        Subscription latest = null;
        for (Subscription s : subs.findByPatientId(me.getId())) {
            if (latest == null || s.getId() > latest.getId()) {
                latest = s;
            }
        }
        return latest == null ? null : Views.subscription(latest, time.today());
    }

    private Subscription usableSubscription(Long patientId) {
        LocalDate today = time.today();
        Subscription best = null;
        for (Subscription s : subs.findByPatientId(patientId)) {
            boolean usable = "ACTIVE".equals(s.getStatus()) && !s.getEndDate().isBefore(today);
            if (usable && (best == null || s.getId() > best.getId())) {
                best = s;
            }
        }
        return best;
    }

    /** Activates a plan. No real payment: it is simply switched on. */
    @Transactional
    public Map<String, Object> activatePlan(User me, Map<String, Object> b) {
        Long planId = Req.id(b, "planId", "Plan");
        Plan plan = plans.findById(planId).orElse(null);
        if (plan == null || !plan.isActive()) {
            throw Req.bad("This plan is not available");
        }
        Subscription existing = usableSubscription(me.getId());
        if (existing != null && existing.getRemaining() > 0) {
            throw Req.bad("You already have an active subscription with consultations remaining");
        }
        if (existing != null) {
            existing.setStatus("EXPIRED");
        }
        LocalDate today = time.today();
        Subscription s = new Subscription();
        s.setPatientId(me.getId());
        s.setPlanId(plan.getId());
        s.setPlanName(plan.getName());
        s.setPrice(plan.getPrice());
        s.setStatus("ACTIVE");
        s.setStartDate(today);
        s.setEndDate(today.plusDays(plan.getValidityDays()));
        s.setTotalConsultations(plan.getConsultationLimit());
        s.setRemaining(plan.getConsultationLimit());
        s = subs.save(s);
        return Views.subscription(s, today);
    }

    // ---------- appointments ----------

    public List<Map<String, Object>> myAppointments(User me) {
        return apptViews.many(appts.findByPatientId(me.getId()), false);
    }

    @Transactional
    public Map<String, Object> book(User me, Map<String, Object> b) {
        Long slotId = Req.id(b, "slotId", "Slot");
        Slot slot = slots.findById(slotId).orElseThrow(() -> Req.notFound("Slot not found"));
        User doctor = users.findById(slot.getDoctorId()).orElse(null);
        if (doctor == null || !doctor.isActive()) {
            throw Req.bad("This doctor is not available");
        }
        if (doctor.isOnLeave()) {
            throw Req.bad("This doctor is currently on leave");
        }
        if (slot.isBooked()) {
            throw Req.bad("This slot has just been booked by someone else");
        }
        if (!LocalDateTime.of(slot.getSlotDate(), slot.getStartTime()).isAfter(time.now())) {
            throw Req.bad("Cannot book a slot in the past");
        }
        Subscription sub = usableSubscription(me.getId());
        if (sub == null) {
            throw Req.bad("You need an active subscription to book. Please activate a plan first.");
        }
        if (sub.getRemaining() <= 0) {
            throw Req.bad("No consultations remaining in your plan");
        }
        // Atomic: only one patient can win the slot even if two click at the same moment.
        if (slots.markBooked(slot.getId()) == 0) {
            throw Req.bad("This slot has just been booked by someone else");
        }
        sub.setRemaining(sub.getRemaining() - 1);

        Appointment a = new Appointment();
        a.setPatientId(me.getId());
        a.setDoctorId(slot.getDoctorId());
        a.setSlotId(slot.getId());
        a.setApptDate(slot.getSlotDate());
        a.setStartTime(slot.getStartTime());
        a.setEndTime(slot.getEndTime());
        a.setStatus(Appointment.BOOKED);
        a.setReason(Req.optional(b, "reason", "Reason", 255));
        a = appts.save(a);
        return Views.appointment(a, me, doctor, false);
    }

    private Appointment myAppointment(User me, Long id) {
        Appointment a = appts.findById(id).orElse(null);
        if (a == null || !a.getPatientId().equals(me.getId())) {
            throw Req.notFound("Appointment not found");
        }
        return a;
    }

    /** Throws if the appointment starts in less than the allowed number of hours. */
    private void checkLeadTime(Appointment a, String verb) {
        LocalDateTime start = LocalDateTime.of(a.getApptDate(), a.getStartTime());
        long minutes = Duration.between(time.now(), start).toMinutes();
        if (minutes < cancelBeforeHours * 60L) {
            throw Req.bad("Appointments can be " + verb + " only " + cancelBeforeHours + " hours before the slot time");
        }
    }

    @Transactional
    public Map<String, Object> cancel(User me, Long id) {
        Appointment a = myAppointment(me, id);
        if (!Appointment.BOOKED.equals(a.getStatus()) && !Appointment.CONFIRMED.equals(a.getStatus())) {
            throw Req.bad("Only booked or confirmed appointments can be cancelled");
        }
        checkLeadTime(a, "cancelled");
        rules.release(a);
        return apptViews.one(a, false);
    }

    @Transactional
    public Map<String, Object> reschedule(User me, Long id, Map<String, Object> b) {
        Appointment a = myAppointment(me, id);
        if (!Appointment.BOOKED.equals(a.getStatus()) && !Appointment.CONFIRMED.equals(a.getStatus())) {
            throw Req.bad("Only booked or confirmed appointments can be rescheduled");
        }
        checkLeadTime(a, "rescheduled");
        Long newSlotId = Req.id(b, "slotId", "Slot");
        Slot ns = slots.findById(newSlotId).orElse(null);
        if (ns == null || !ns.getDoctorId().equals(a.getDoctorId())) {
            throw Req.bad("Please choose a slot of the same doctor");
        }
        if (ns.getId().equals(a.getSlotId())) {
            throw Req.bad("That is your current slot. Pick a different one.");
        }
        if (ns.isBooked()) {
            throw Req.bad("This slot has just been booked by someone else");
        }
        if (!LocalDateTime.of(ns.getSlotDate(), ns.getStartTime()).isAfter(time.now())) {
            throw Req.bad("Cannot reschedule to a past slot");
        }
        User doctor = users.findById(a.getDoctorId()).orElse(null);
        if (doctor == null || !doctor.isActive() || doctor.isOnLeave()) {
            throw Req.bad("This doctor is currently on leave");
        }
        if (slots.markBooked(ns.getId()) == 0) {
            throw Req.bad("This slot has just been booked by someone else");
        }
        slots.findById(a.getSlotId()).ifPresent(old -> old.setBooked(false));
        a.setSlotId(ns.getId());
        a.setApptDate(ns.getSlotDate());
        a.setStartTime(ns.getStartTime());
        a.setEndTime(ns.getEndTime());
        a.setStatus(Appointment.BOOKED);
        return apptViews.one(a, false);
    }
}
