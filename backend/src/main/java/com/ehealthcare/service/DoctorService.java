package com.ehealthcare.service;

import com.ehealthcare.entity.Appointment;
import com.ehealthcare.entity.Slot;
import com.ehealthcare.entity.User;
import com.ehealthcare.repository.AppointmentRepository;
import com.ehealthcare.repository.SlotRepository;
import com.ehealthcare.repository.UserRepository;
import com.ehealthcare.util.AppTime;
import com.ehealthcare.util.Req;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything a logged-in doctor can do. */
@Service
public class DoctorService {

    private final UserRepository users;
    private final SlotRepository slots;
    private final AppointmentRepository appts;
    private final SlotService slotService;
    private final AppointmentRules rules;
    private final ApptViews apptViews;
    private final AppTime time;

    public DoctorService(UserRepository users, SlotRepository slots, AppointmentRepository appts,
                         SlotService slotService, AppointmentRules rules, ApptViews apptViews, AppTime time) {
        this.users = users;
        this.slots = slots;
        this.appts = appts;
        this.slotService = slotService;
        this.rules = rules;
        this.apptViews = apptViews;
        this.time = time;
    }

    // ---------- profile ----------

    /** Shared by the doctor's own profile page and the admin's edit-doctor form. */
    public static void applyDoctorFields(User d, Map<String, Object> b) {
        if (b.containsKey("name")) {
            d.setName(Req.required(b, "name", "Name", 100));
        }
        if (b.containsKey("phone")) {
            d.setPhone(Req.phone(b, "phone"));
        }
        if (b.containsKey("specialization")) {
            d.setSpecialization(Req.required(b, "specialization", "Specialization", 100));
        }
        if (b.containsKey("qualification")) {
            d.setQualification(Req.optional(b, "qualification", "Qualification", 150));
        }
        if (b.containsKey("experienceYears")) {
            Integer years = Req.integer(b, "experienceYears", "Experience");
            if (years != null && (years < 0 || years > 80)) {
                throw Req.bad("Experience must be between 0 and 80 years");
            }
            d.setExperienceYears(years == null ? 0 : years);
        }
        if (b.containsKey("consultationFee")) {
            Double fee = Req.number(b, "consultationFee", "Consultation fee");
            if (fee != null && fee < 0) {
                throw Req.bad("Consultation fee cannot be negative");
            }
            d.setConsultationFee(fee == null ? 0.0 : fee);
        }
        if (b.containsKey("bio")) {
            d.setBio(Req.optional(b, "bio", "Bio", 1000));
        }
        if (b.containsKey("clinicAddress")) {
            d.setClinicAddress(Req.optional(b, "clinicAddress", "Clinic address", 255));
        }
    }

    @Transactional
    public Map<String, Object> updateProfile(User me, Map<String, Object> b) {
        Req.required(b, "name", "Name", 100);
        Req.required(b, "specialization", "Specialization", 100);
        applyDoctorFields(me, b);
        return Views.user(users.save(me));
    }

    @Transactional
    public Map<String, Object> setAvailability(User me, Map<String, Object> b) {
        me.setOnLeave(!Req.bool(b, "available"));
        return Views.user(users.save(me));
    }

    // ---------- slots ----------

    public List<Map<String, Object>> mySlots(User me) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Slot s : slots.findByDoctorIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(me.getId(), time.today())) {
            out.add(Views.slot(s));
        }
        return out;
    }

    @Transactional
    public List<Map<String, Object>> addSlots(User me, Map<String, Object> b) {
        LocalDate date = Req.requiredDate(b, "date", "Date");
        LocalTime start = Req.requiredTime(b, "startTime", "Start time");
        LocalTime end = Req.requiredTime(b, "endTime", "End time");
        Integer dur = Req.integer(b, "durationMinutes", "Slot duration");
        int minutes = dur == null ? 30 : dur;
        if (minutes < 5 || minutes > 240) {
            throw Req.bad("Slot duration must be between 5 and 240 minutes");
        }
        if (date.isBefore(time.today())) {
            throw Req.bad("Cannot add slots in the past");
        }
        if (!end.isAfter(start)) {
            throw Req.bad("End time must be after start time");
        }
        if ((end.toSecondOfDay() - start.toSecondOfDay()) / 60 < minutes) {
            throw Req.bad("Time range is shorter than the slot duration");
        }
        List<Slot> created = slotService.generate(me.getId(), date, start, end, minutes);
        if (created.isEmpty()) {
            throw Req.bad("These slots overlap with existing slots");
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Slot s : created) {
            out.add(Views.slot(s));
        }
        return out;
    }

    @Transactional
    public Map<String, Object> copySlots(User me, Map<String, Object> b) {
        LocalDate from = Req.requiredDate(b, "fromDate", "Source date");
        List<Slot> source = slots.findByDoctorIdAndSlotDateOrderByStartTimeAsc(me.getId(), from);
        if (source.isEmpty()) {
            throw Req.bad("There are no slots on the selected source date");
        }
        List<LocalDate> targets = new ArrayList<>();
        Object raw = b.get("toDates");
        if (raw instanceof List<?>) {
            for (Object o : (List<?>) raw) {
                targets.add(Req.date(String.valueOf(o), "Target date"));
            }
        }
        if (targets.isEmpty()) {
            throw Req.bad("Choose at least one target date");
        }
        if (targets.size() > 31) {
            throw Req.bad("You can copy to at most 31 dates at a time");
        }
        int created = 0;
        int skipped = 0;
        LocalDate today = time.today();
        for (LocalDate d : targets) {
            if (d.isBefore(today)) {
                skipped += source.size();
                continue;
            }
            for (Slot s : source) {
                int minutes = (s.getEndTime().toSecondOfDay() - s.getStartTime().toSecondOfDay()) / 60;
                List<Slot> made = slotService.generate(me.getId(), d, s.getStartTime(), s.getEndTime(), minutes);
                if (made.isEmpty()) {
                    skipped++;
                } else {
                    created++;
                }
            }
        }
        if (created == 0) {
            throw Req.bad("Nothing copied: the target dates already have overlapping slots");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("created", created);
        out.put("skipped", skipped);
        return out;
    }

    @Transactional
    public Map<String, Object> deleteSlot(User me, Long id) {
        Slot s = slots.findById(id).orElse(null);
        if (s == null || !s.getDoctorId().equals(me.getId())) {
            throw Req.notFound("Slot not found");
        }
        if (s.isBooked()) {
            throw Req.bad("A booked slot cannot be deleted. Cancel the appointment first.");
        }
        slots.delete(s);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("message", "Slot deleted");
        return out;
    }

    // ---------- appointments ----------

    public List<Map<String, Object>> myAppointments(User me) {
        return apptViews.many(appts.findByDoctorId(me.getId()), true);
    }

    private Appointment myAppointment(User me, Long id) {
        Appointment a = appts.findById(id).orElse(null);
        if (a == null || !a.getDoctorId().equals(me.getId())) {
            throw Req.notFound("Appointment not found");
        }
        return a;
    }

    @Transactional
    public Map<String, Object> changeStatus(User me, Long id, Map<String, Object> b) {
        Appointment a = myAppointment(me, id);
        rules.changeStatus(a, Req.text(b, "status"));
        return apptViews.one(a, true);
    }

    @Transactional
    public Map<String, Object> saveNotes(User me, Long id, Map<String, Object> b) {
        Appointment a = myAppointment(me, id);
        String notes = Req.optional(b, "notes", "Notes", 500);
        a.setDoctorNotes(notes);
        return apptViews.one(a, true);
    }
}
