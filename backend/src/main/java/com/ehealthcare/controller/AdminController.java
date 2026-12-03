package com.ehealthcare.controller;

import com.ehealthcare.entity.Role;
import com.ehealthcare.security.CurrentUser;
import com.ehealthcare.service.AdminService;
import com.ehealthcare.util.Req;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService service;
    private final CurrentUser current;

    public AdminController(AdminService service, CurrentUser current) {
        this.service = service;
        this.current = current;
    }

    private void admin() {
        current.require(Role.ADMIN);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        admin();
        return service.stats();
    }

    @GetMapping("/reports")
    public Map<String, Object> reports() {
        admin();
        return service.reports();
    }

    @GetMapping("/subscriptions")
    public List<Map<String, Object>> subscriptions() {
        admin();
        return service.allSubscriptions();
    }

    // ----- patients -----

    @GetMapping("/patients")
    public List<Map<String, Object>> patients() {
        admin();
        return service.listUsers(Role.PATIENT);
    }

    @PutMapping("/patients/{id}/status")
    public Map<String, Object> patientStatus(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.setActive(Role.PATIENT, id, Req.safe(body));
    }

    @DeleteMapping("/patients/{id}")
    public Map<String, Object> deletePatient(@PathVariable Long id) {
        admin();
        return service.deleteUser(Role.PATIENT, id);
    }

    // ----- doctors -----

    @GetMapping("/doctors")
    public List<Map<String, Object>> doctors() {
        admin();
        return service.listUsers(Role.DOCTOR);
    }

    @PostMapping("/doctors")
    public Map<String, Object> createDoctor(@RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.createDoctor(Req.safe(body));
    }

    @PutMapping("/doctors/{id}")
    public Map<String, Object> updateDoctor(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.updateDoctor(id, Req.safe(body));
    }

    @PutMapping("/doctors/{id}/status")
    public Map<String, Object> doctorStatus(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.setActive(Role.DOCTOR, id, Req.safe(body));
    }

    @DeleteMapping("/doctors/{id}")
    public Map<String, Object> deleteDoctor(@PathVariable Long id) {
        admin();
        return service.deleteUser(Role.DOCTOR, id);
    }

    // ----- appointments -----

    @GetMapping("/appointments")
    public List<Map<String, Object>> appointments() {
        admin();
        return service.allAppointments();
    }

    @PutMapping("/appointments/{id}/status")
    public Map<String, Object> appointmentStatus(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.changeAppointmentStatus(id, Req.safe(body));
    }

    // ----- plans -----

    @GetMapping("/plans")
    public List<Map<String, Object>> plans() {
        admin();
        return service.allPlans();
    }

    @PostMapping("/plans")
    public Map<String, Object> createPlan(@RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.createPlan(Req.safe(body));
    }

    @PutMapping("/plans/{id}")
    public Map<String, Object> updatePlan(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.updatePlan(id, Req.safe(body));
    }

    @PutMapping("/plans/{id}/status")
    public Map<String, Object> planStatus(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        admin();
        return service.setPlanActive(id, Req.safe(body));
    }
}
