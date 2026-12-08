package com.nishantpatel.laundry.api;

import com.nishantpatel.laundry.api.ApiDtos.UserView;
import com.nishantpatel.laundry.domain.UserAccount;
import com.nishantpatel.laundry.service.PlatformService;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PlatformController {

    private final PlatformService platform;

    public PlatformController(PlatformService platform) {
        this.platform = platform;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "laundry-order-management-api");
    }

    @GetMapping("/api/me")
    public UserView me(Authentication auth) {
        UserAccount user = platform.current(auth.getName());
        return platform.userView(user);
    }
}
