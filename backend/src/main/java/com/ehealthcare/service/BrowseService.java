package com.ehealthcare.service;

import com.ehealthcare.entity.Plan;
import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.Slot;
import com.ehealthcare.entity.User;
import com.ehealthcare.repository.PlanRepository;
import com.ehealthcare.repository.SlotRepository;
import com.ehealthcare.repository.UserRepository;
import com.ehealthcare.util.AppTime;
import com.ehealthcare.util.Req;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/** Read-only lookups: public plans / specializations and the doctor directory for patients. */
@Service
public class BrowseService {

    private final PlanRepository plans;
    private final UserRepository users;
    private final SlotRepository slots;
    private final AppTime time;

    public BrowseService(PlanRepository plans, UserRepository users, SlotRepository slots, AppTime time) {
        this.plans = plans;
        this.users = users;
        this.slots = slots;
        this.time = time;
    }

    public List<Map<String, Object>> activePlans() {
        List<Plan> list = new ArrayList<>();
        for (Plan p : plans.findAll()) {
            if (p.isActive()) {
                list.add(p);
            }
        }
        list.sort((x, y) -> Double.compare(x.getPrice(), y.getPrice()));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Plan p : list) {
            out.add(Views.plan(p));
        }
        return out;
    }

    private List<User> availableDoctors() {
        List<User> list = new ArrayList<>();
        for (User u : users.findByRole(Role.DOCTOR)) {
            if (u.isActive() && !u.isOnLeave()) {
                list.add(u);
            }
        }
        return list;
    }

    public List<String> specializations() {
        TreeSet<String> set = new TreeSet<>();
        for (User u : availableDoctors()) {
            if (u.getSpecialization() != null && !u.getSpecialization().isBlank()) {
                set.add(u.getSpecialization());
            }
        }
        return new ArrayList<>(set);
    }

    public List<Map<String, Object>> doctors(String specialization, String name) {
        LocalDateTime now = time.now();
        LocalDate today = time.today();
        String nameLower = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        List<Map<String, Object>> out = new ArrayList<>();
        for (User d : availableDoctors()) {
            if (specialization != null && !specialization.isBlank() && !specialization.equals(d.getSpecialization())) {
                continue;
            }
            if (!nameLower.isEmpty() && !d.getName().toLowerCase(Locale.ROOT).contains(nameLower)) {
                continue;
            }
            int free = 0;
            for (Slot s : slots.findByDoctorIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(d.getId(), today)) {
                if (!s.isBooked() && LocalDateTime.of(s.getSlotDate(), s.getStartTime()).isAfter(now)) {
                    free++;
                }
            }
            Map<String, Object> m = Views.user(d);
            m.put("availableSlots", free);
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> doctor(Long id) {
        User d = users.findByIdAndRole(id, Role.DOCTOR).orElse(null);
        if (d == null || !d.isActive()) {
            throw Req.notFound("Doctor not found");
        }
        return Views.user(d);
    }

    /** Future slots of one doctor (booked ones included so the page can show them greyed out). */
    public List<Map<String, Object>> doctorSlots(Long id, String date) {
        List<Map<String, Object>> out = new ArrayList<>();
        User d = users.findByIdAndRole(id, Role.DOCTOR).orElse(null);
        if (d == null || !d.isActive() || d.isOnLeave()) {
            return out;
        }
        List<Slot> list;
        if (date != null && !date.isBlank()) {
            list = slots.findByDoctorIdAndSlotDateOrderByStartTimeAsc(id, Req.date(date, "Date"));
        } else {
            list = slots.findByDoctorIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(id, time.today());
        }
        LocalDateTime now = time.now();
        for (Slot s : list) {
            if (LocalDateTime.of(s.getSlotDate(), s.getStartTime()).isAfter(now)) {
                out.add(Views.slot(s));
            }
        }
        return out;
    }
}
