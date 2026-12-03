package com.ehealthcare.controller;

import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.User;
import com.ehealthcare.security.CurrentUser;
import com.ehealthcare.service.DoctorService;
import com.ehealthcare.service.Views;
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
@RequestMapping("/api/doctor")
public class DoctorController {

    private final DoctorService service;
    private final CurrentUser current;

    public DoctorController(DoctorService service, CurrentUser current) {
        this.service = service;
        this.current = current;
    }

    private User me() {
        return current.require(Role.DOCTOR);
    }

    @GetMapping("/profile")
    public Map<String, Object> profile() {
        return Views.user(me());
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(@RequestBody(required = false) Map<String, Object> body) {
        return service.updateProfile(me(), Req.safe(body));
    }

    @PutMapping("/availability")
    public Map<String, Object> availability(@RequestBody(required = false) Map<String, Object> body) {
        return service.setAvailability(me(), Req.safe(body));
    }

    @GetMapping("/slots")
    public List<Map<String, Object>> slots() {
        return service.mySlots(me());
    }

    @PostMapping("/slots")
    public List<Map<String, Object>> addSlots(@RequestBody(required = false) Map<String, Object> body) {
        return service.addSlots(me(), Req.safe(body));
    }

    @PostMapping("/slots/copy")
    public Map<String, Object> copySlots(@RequestBody(required = false) Map<String, Object> body) {
        return service.copySlots(me(), Req.safe(body));
    }

    @DeleteMapping("/slots/{id}")
    public Map<String, Object> deleteSlot(@PathVariable Long id) {
        return service.deleteSlot(me(), id);
    }

    @GetMapping("/appointments")
    public List<Map<String, Object>> appointments() {
        return service.myAppointments(me());
    }

    @PutMapping("/appointments/{id}/status")
    public Map<String, Object> status(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return service.changeStatus(me(), id, Req.safe(body));
    }

    @PutMapping("/appointments/{id}/notes")
    public Map<String, Object> notes(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return service.saveNotes(me(), id, Req.safe(body));
    }
}
