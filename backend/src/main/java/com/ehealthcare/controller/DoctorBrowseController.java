package com.ehealthcare.controller;

import com.ehealthcare.entity.Role;
import com.ehealthcare.security.CurrentUser;
import com.ehealthcare.service.BrowseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** The doctor directory, for logged-in patients. */
@RestController
@RequestMapping("/api/doctors")
public class DoctorBrowseController {

    private final BrowseService browse;
    private final CurrentUser current;

    public DoctorBrowseController(BrowseService browse, CurrentUser current) {
        this.browse = browse;
        this.current = current;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String specialization,
                                          @RequestParam(required = false) String name) {
        current.require(Role.PATIENT);
        return browse.doctors(specialization, name);
    }

    @GetMapping("/{id}")
    public Map<String, Object> one(@PathVariable Long id) {
        current.require(Role.PATIENT);
        return browse.doctor(id);
    }

    @GetMapping("/{id}/slots")
    public List<Map<String, Object>> slots(@PathVariable Long id, @RequestParam(required = false) String date) {
        current.require(Role.PATIENT);
        return browse.doctorSlots(id, date);
    }
}
