package com.alertanorte.backend.controller;

import com.alertanorte.backend.service.OfficialDataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/official-data")
public class OfficialDataController {

    private final OfficialDataService officialDataService;

    public OfficialDataController(OfficialDataService officialDataService) {
        this.officialDataService = officialDataService;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return officialDataService.getOverview();
    }
}
