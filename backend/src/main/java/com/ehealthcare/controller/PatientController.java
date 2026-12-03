package com.ehealthcare.controller;

import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.User;
import com.ehealthcare.security.CurrentUser;
import com.ehealthcare.service.PatientService;
import com.ehealthcare.util.Req;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/patient")
public class PatientController {

    private final PatientService service;
    private final CurrentUser current;

    public PatientController(PatientService service, CurrentUser current) {
        this.service = service;
        this.current = current;
    }

    private User me() {
        return current.require(Role.PATIENT);
    }

    @GetMapping("/profile")
    public Map<String, Object> profile() {
        return com.ehealthcare.service.Views.user(me());
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(@RequestBody(required = false) Map<String, Object> body) {
        return service.updateProfile(me(), Req.safe(body));
    }

    @GetMapping("/subscription")
    public Map<String, Object> subscription() {
        return service.currentSubscription(me());
    }

    @PostMapping("/subscription")
    public Map<String, Object> activate(@RequestBody(required = false) Map<String, Object> body) {
        return service.activatePlan(me(), Req.safe(body));
    }

    @GetMapping("/appointments")
    public List<Map<String, Object>> appointments() {
        return service.myAppointments(me());
    }

    @PostMapping("/appointments")
    public Map<String, Object> book(@RequestBody(required = false) Map<String, Object> body) {
        return service.book(me(), Req.safe(body));
    }

    @PutMapping("/appointments/{id}/cancel")
    public Map<String, Object> cancel(@PathVariable Long id) {
        return service.cancel(me(), id);
    }

    @PutMapping("/appointments/{id}/reschedule")
    public Map<String, Object> reschedule(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return service.reschedule(me(), id, Req.safe(body));
    }
}
