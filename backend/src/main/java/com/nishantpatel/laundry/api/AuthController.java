package com.nishantpatel.laundry.api;

import com.nishantpatel.laundry.api.ApiDtos.*;
import com.nishantpatel.laundry.service.PlatformService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final PlatformService platform;

    public AuthController(PlatformService platform) {
        this.platform = platform;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return platform.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return platform.login(request);
    }
}
