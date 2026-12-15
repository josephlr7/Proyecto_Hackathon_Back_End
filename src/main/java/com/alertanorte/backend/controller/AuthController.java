package com.alertanorte.backend.controller;

import com.alertanorte.backend.dto.AdminLoginRequest;
import com.alertanorte.backend.service.AdminAuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AdminAuthService adminAuthService;

    public AuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @PostMapping("/admin-login")
    public Map<String, Object> adminLogin(@Valid @RequestBody AdminLoginRequest request) {
        return adminAuthService.login(request.pin());
    }

    @GetMapping("/verify")
    public Map<String, Object> verify(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        boolean valid = adminAuthService.isValidAdminToken(token);
        return Map.of(
            "authenticated", valid,
            "role", valid ? "VERIFICADOR_OFICIAL" : "CIUDADANO"
        );
    }
}
