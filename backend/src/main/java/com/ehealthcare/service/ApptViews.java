package com.ehealthcare.service;

import com.ehealthcare.entity.Appointment;
import com.ehealthcare.entity.User;
import com.ehealthcare.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds appointment JSON including the patient's and doctor's names. */
@Component
public class ApptViews {

    private final UserRepository users;

    public ApptViews(UserRepository users) {
        this.users = users;
    }

    public Map<String, Object> one(Appointment a, boolean withNotes) {
        User patient = users.findById(a.getPatientId()).orElse(null);
        User doctor = users.findById(a.getDoctorId()).orElse(null);
        return Views.appointment(a, patient, doctor, withNotes);
    }

    /** Sorts newest first. */
    public List<Map<String, Object>> many(List<Appointment> list, boolean withNotes) {
        List<Appointment> sorted = new ArrayList<>(list);
        sorted.sort(Views::newestFirst);
        Set<Long> ids = new HashSet<>();
        for (Appointment a : sorted) {
            ids.add(a.getPatientId());
            ids.add(a.getDoctorId());
        }
        Map<Long, User> byId = new HashMap<>();
        for (User u : users.findAllById(ids)) {
            byId.put(u.getId(), u);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Appointment a : sorted) {
            out.add(Views.appointment(a, byId.get(a.getPatientId()), byId.get(a.getDoctorId()), withNotes));
        }
        return out;
    }
}
