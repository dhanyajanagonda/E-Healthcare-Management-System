package com.ehealthcare.service;

import com.ehealthcare.entity.Appointment;
import com.ehealthcare.entity.Plan;
import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.Subscription;
import com.ehealthcare.entity.User;
import com.ehealthcare.exception.ApiException;
import com.ehealthcare.repository.AppointmentRepository;
import com.ehealthcare.repository.PlanRepository;
import com.ehealthcare.repository.SlotRepository;
import com.ehealthcare.repository.SubscriptionRepository;
import com.ehealthcare.repository.UserRepository;
import com.ehealthcare.util.AppTime;
import com.ehealthcare.util.Req;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything the administrator can do. */
@Service
public class AdminService {

    private final UserRepository users;
    private final PlanRepository plans;
    private final SlotRepository slots;
    private final AppointmentRepository appts;
    private final SubscriptionRepository subs;
    private final AppointmentRules rules;
    private final ApptViews apptViews;
    private final PasswordEncoder encoder;
    private final AppTime time;

    public AdminService(UserRepository users, PlanRepository plans, SlotRepository slots,
                        AppointmentRepository appts, SubscriptionRepository subs, AppointmentRules rules,
                        ApptViews apptViews, PasswordEncoder encoder, AppTime time) {
        this.users = users;
        this.plans = plans;
        this.slots = slots;
        this.appts = appts;
        this.subs = subs;
        this.rules = rules;
        this.apptViews = apptViews;
        this.encoder = encoder;
        this.time = time;
    }

    // ---------- dashboard ----------

    public Map<String, Object> stats() {
        LocalDate today = time.today();
        List<Appointment> all = appts.findAll();
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (Appointment a : all) {
            byStatus.merge(a.getStatus(), 1, Integer::sum);
        }
        int active = 0;
        for (Subscription s : subs.findAll()) {
            if ("ACTIVE".equals(s.getStatus()) && !s.getEndDate().isBefore(today)) {
                active++;
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("patients", users.findByRole(Role.PATIENT).size());
        m.put("doctors", users.findByRole(Role.DOCTOR).size());
        m.put("appointments", all.size());
        m.put("activeSubscriptions", active);
        m.put("plans", plans.count());
        m.put("byStatus", byStatus);
        return m;
    }

    public Map<String, Object> reports() {
        LocalDate today = time.today();
        List<Appointment> valid = new ArrayList<>();
        for (Appointment a : appts.findAll()) {
            if (!Appointment.CANCELLED.equals(a.getStatus())) {
                valid.add(a);
            }
        }
        List<Map<String, Object>> perDay = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            int count = 0;
            for (Appointment a : valid) {
                if (a.getApptDate().equals(d)) {
                    count++;
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", d.toString());
            row.put("count", count);
            perDay.add(row);
        }
        Map<Long, String> specOf = new HashMap<>();
        for (User d : users.findByRole(Role.DOCTOR)) {
            specOf.put(d.getId(), d.getSpecialization() == null ? "Other" : d.getSpecialization());
        }
        Map<String, Integer> bySpec = new HashMap<>();
        for (Appointment a : valid) {
            String spec = specOf.get(a.getDoctorId());
            if (spec != null) {
                bySpec.merge(spec, 1, Integer::sum);
            }
        }
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(bySpec.entrySet());
        entries.sort((x, y) -> y.getValue() - x.getValue());
        List<Map<String, Object>> top = new ArrayList<>();
        for (int i = 0; i < entries.size() && i < 6; i++) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", entries.get(i).getKey());
            row.put("count", entries.get(i).getValue());
            top.add(row);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("perDay", perDay);
        m.put("bySpecialization", top);
        return m;
    }

    public List<Map<String, Object>> allSubscriptions() {
        LocalDate today = time.today();
        List<Subscription> list = new ArrayList<>(subs.findAll());
        list.sort((x, y) -> Long.compare(y.getId(), x.getId()));
        Map<Long, User> byId = new HashMap<>();
        for (User u : users.findAll()) {
            byId.put(u.getId(), u);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Subscription s : list) {
            Map<String, Object> m = Views.subscription(s, today);
            User p = byId.get(s.getPatientId());
            m.put("patientName", p == null ? "" : p.getName());
            m.put("patientEmail", p == null ? "" : p.getEmail());
            out.add(m);
        }
        return out;
    }

    // ---------- patients and doctors ----------

    public List<Map<String, Object>> listUsers(Role role) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users.findByRole(role)) {
            out.add(Views.user(u));
        }
        return out;
    }

    private User findUser(Role role, Long id) {
        return users.findByIdAndRole(id, role).orElseThrow(() -> Req.notFound("Record not found"));
    }

    @Transactional
    public Map<String, Object> setActive(Role role, Long id, Map<String, Object> b) {
        if (!b.containsKey("active")) {
            throw Req.bad("active (true or false) is required");
        }
        User u = findUser(role, id);
        u.setActive(Req.bool(b, "active"));
        return Views.user(users.save(u));
    }

    @Transactional
    public Map<String, Object> deleteUser(Role role, Long id) {
        User u = findUser(role, id);
        if (appts.existsByPatientIdOrDoctorId(u.getId(), u.getId())) {
            throw Req.bad("Cannot delete: this record has appointments. Deactivate it instead.");
        }
        if (role == Role.DOCTOR) {
            slots.deleteByDoctorId(u.getId());
        } else {
            subs.deleteByPatientId(u.getId());
        }
        users.delete(u);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("message", "Deleted");
        return m;
    }

    @Transactional
    public Map<String, Object> createDoctor(Map<String, Object> b) {
        String email = Req.email(b);
        String name = Req.required(b, "name", "Name", 100);
        String spec = Req.required(b, "specialization", "Specialization", 100);
        String password = Req.text(b, "password");
        Req.checkPassword(password);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        User d = new User();
        d.setRole(Role.DOCTOR);
        d.setActive(true);
        d.setEmail(email);
        d.setName(name);
        d.setSpecialization(spec);
        d.setPassword(encoder.encode(password));
        d.setExperienceYears(0);
        d.setConsultationFee(0.0);
        DoctorService.applyDoctorFields(d, b);
        return Views.user(users.save(d));
    }

    @Transactional
    public Map<String, Object> updateDoctor(Long id, Map<String, Object> b) {
        User d = findUser(Role.DOCTOR, id);
        DoctorService.applyDoctorFields(d, b);
        return Views.user(users.save(d));
    }

    // ---------- appointments ----------

    public List<Map<String, Object>> allAppointments() {
        return apptViews.many(appts.findAll(), true);
    }

    @Transactional
    public Map<String, Object> changeAppointmentStatus(Long id, Map<String, Object> b) {
        Appointment a = appts.findById(id).orElseThrow(() -> Req.notFound("Appointment not found"));
        rules.changeStatus(a, Req.text(b, "status"));
        return apptViews.one(a, true);
    }

    // ---------- plans ----------

    public List<Map<String, Object>> allPlans() {
        List<Plan> list = new ArrayList<>(plans.findAll());
        list.sort((x, y) -> Long.compare(x.getId(), y.getId()));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Plan p : list) {
            out.add(Views.plan(p));
        }
        return out;
    }

    private void fillPlan(Plan p, Map<String, Object> b) {
        String name = Req.required(b, "name", "Plan name", 100);
        Double price = Req.number(b, "price", "Price");
        Integer days = Req.integer(b, "validityDays", "Validity");
        Integer limit = Req.integer(b, "consultationLimit", "Consultation limit");
        if (price == null || price < 0) {
            throw Req.bad("Price is required and cannot be negative");
        }
        if (days == null || days <= 0) {
            throw Req.bad("Validity (days) must be greater than 0");
        }
        if (limit == null || limit <= 0) {
            throw Req.bad("Consultation limit must be greater than 0");
        }
        p.setName(name);
        p.setPrice(price);
        p.setValidityDays(days);
        p.setConsultationLimit(limit);
        p.setDescription(Req.optional(b, "description", "Description", 500));
    }

    @Transactional
    public Map<String, Object> createPlan(Map<String, Object> b) {
        Plan p = new Plan();
        fillPlan(p, b);
        p.setActive(true);
        return Views.plan(plans.save(p));
    }

    @Transactional
    public Map<String, Object> updatePlan(Long id, Map<String, Object> b) {
        Plan p = plans.findById(id).orElseThrow(() -> Req.notFound("Plan not found"));
        fillPlan(p, b);
        return Views.plan(plans.save(p));
    }

    @Transactional
    public Map<String, Object> setPlanActive(Long id, Map<String, Object> b) {
        if (!b.containsKey("active")) {
            throw Req.bad("active (true or false) is required");
        }
        Plan p = plans.findById(id).orElseThrow(() -> Req.notFound("Plan not found"));
        p.setActive(Req.bool(b, "active"));
        return Views.plan(plans.save(p));
    }
}
