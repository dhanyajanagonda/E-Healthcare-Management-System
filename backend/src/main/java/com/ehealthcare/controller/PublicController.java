package com.ehealthcare.controller;

import com.ehealthcare.service.BrowseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Open to everyone (used by the landing page). */
@RestController
@RequestMapping("/api")
public class PublicController {

    private final BrowseService browse;

    public PublicController(BrowseService browse) {
        this.browse = browse;
    }

    @GetMapping("/plans")
    public List<Map<String, Object>> plans() {
        return browse.activePlans();
    }

    @GetMapping("/specializations")
    public List<String> specializations() {
        return browse.specializations();
    }
}
