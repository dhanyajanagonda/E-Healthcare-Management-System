package com.ehealthcare.service;

import com.ehealthcare.entity.Appointment;
import com.ehealthcare.entity.Plan;
import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.Slot;
import com.ehealthcare.entity.Subscription;
import com.ehealthcare.entity.User;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/** Turns entities into the JSON shapes the frontend expects (same field names as the mock server). */
public final class Views {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private Views() {
    }

    public static String time(LocalTime t) {
        return t == null ? "" : t.format(TIME);
    }

    public static String date(LocalDate d) {
        return d == null ? "" : d.toString();
    }

    private static String s(String v) {
        return v == null ? "" : v;
    }

    /** Never includes the password. */
    public static Map<String, Object> user(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("name", u.getName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole().name());
        m.put("active", u.isActive());
        m.put("phone", s(u.getPhone()));
        m.put("gender", s(u.getGender()));
        m.put("dob", date(u.getDob()));
        if (u.getRole() == Role.DOCTOR) {
            m.put("specialization", s(u.getSpecialization()));
            m.put("qualification", s(u.getQualification()));
            m.put("experienceYears", u.getExperienceYears() == null ? Integer.valueOf(0) : u.getExperienceYears());
            m.put("consultationFee", u.getConsultationFee() == null ? Double.valueOf(0) : u.getConsultationFee());
            m.put("bio", s(u.getBio()));
            m.put("clinicAddress", s(u.getClinicAddress()));
            m.put("onLeave", u.isOnLeave());
        } else {
            m.put("address", s(u.getAddress()));
            m.put("bloodGroup", s(u.getBloodGroup()));
        }
        return m;
    }

    public static Map<String, Object> plan(Plan p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("price", p.getPrice());
        m.put("validityDays", p.getValidityDays());
        m.put("consultationLimit", p.getConsultationLimit());
        m.put("description", s(p.getDescription()));
        m.put("active", p.isActive());
        return m;
    }

    public static Map<String, Object> slot(Slot sl) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", sl.getId());
        m.put("doctorId", sl.getDoctorId());
        m.put("date", date(sl.getSlotDate()));
        m.put("startTime", time(sl.getStartTime()));
        m.put("endTime", time(sl.getEndTime()));
        m.put("booked", sl.isBooked());
        return m;
    }

    /** An ACTIVE subscription whose end date has passed is shown as EXPIRED. */
    public static Map<String, Object> subscription(Subscription sub, LocalDate today) {
        String status = sub.getStatus();
        if ("ACTIVE".equals(status) && sub.getEndDate().isBefore(today)) {
            status = "EXPIRED";
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", sub.getId());
        m.put("patientId", sub.getPatientId());
        m.put("planId", sub.getPlanId());
        m.put("planName", sub.getPlanName());
        m.put("price", sub.getPrice());
        m.put("status", status);
        m.put("startDate", date(sub.getStartDate()));
        m.put("endDate", date(sub.getEndDate()));
        m.put("totalConsultations", sub.getTotalConsultations());
        m.put("remaining", sub.getRemaining());
        return m;
    }

    /** patient / doctor may be null if the account no longer exists. Doctor notes are shown only when withNotes is true. */
    public static Map<String, Object> appointment(Appointment a, User patient, User doctor, boolean withNotes) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("patientId", a.getPatientId());
        m.put("doctorId", a.getDoctorId());
        m.put("slotId", a.getSlotId());
        m.put("date", date(a.getApptDate()));
        m.put("startTime", time(a.getStartTime()));
        m.put("endTime", time(a.getEndTime()));
        m.put("status", a.getStatus());
        m.put("reason", s(a.getReason()));
        m.put("createdAt", a.getCreatedAt() == null ? "" : a.getCreatedAt().toString());
        if (withNotes) {
            m.put("doctorNotes", s(a.getDoctorNotes()));
        }
        m.put("patientName", patient == null ? "" : s(patient.getName()));
        m.put("patientPhone", patient == null ? "" : s(patient.getPhone()));
        m.put("patientGender", patient == null ? "" : s(patient.getGender()));
        m.put("doctorName", doctor == null ? "" : s(doctor.getName()));
        m.put("specialization", doctor == null ? "" : s(doctor.getSpecialization()));
        Double fee = doctor == null ? null : doctor.getConsultationFee();
        m.put("consultationFee", fee == null ? Double.valueOf(0) : fee);
        m.put("clinicAddress", doctor == null ? "" : s(doctor.getClinicAddress()));
        return m;
    }

    /** Newest first. */
    public static int newestFirst(Appointment x, Appointment y) {
        int c = y.getApptDate().compareTo(x.getApptDate());
        if (c != 0) {
            return c;
        }
        return y.getStartTime().compareTo(x.getStartTime());
    }
}
