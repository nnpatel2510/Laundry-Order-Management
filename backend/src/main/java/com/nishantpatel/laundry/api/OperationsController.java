package com.nishantpatel.laundry.api;

import com.nishantpatel.laundry.api.ApiDtos.AssignRequest;
import com.nishantpatel.laundry.api.ApiDtos.DashboardView;
import com.nishantpatel.laundry.api.ApiDtos.MeasurementRequest;
import com.nishantpatel.laundry.api.ApiDtos.OrderView;
import com.nishantpatel.laundry.api.ApiDtos.PageView;
import com.nishantpatel.laundry.api.ApiDtos.ServiceRequest;
import com.nishantpatel.laundry.api.ApiDtos.ServiceView;
import com.nishantpatel.laundry.api.ApiDtos.StaffRequest;
import com.nishantpatel.laundry.api.ApiDtos.StatusRequest;
import com.nishantpatel.laundry.api.ApiDtos.UserView;
import com.nishantpatel.laundry.domain.UserAccount;
import com.nishantpatel.laundry.service.PlatformService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff work queues and administrator operations. */
@RestController
@RequestMapping("/api")
public class OperationsController {

    private final PlatformService platform;

    public OperationsController(PlatformService platform) {
        this.platform = platform;
    }

    @GetMapping("/staff/orders")
    public List<OrderView> staffOrders(Authentication authentication) {
        return platform.staffOrders(currentUser(authentication));
    }

    @PatchMapping("/orders/{orderId}/status")
    public OrderView advanceStatus(
            Authentication authentication,
            @PathVariable Long orderId,
            @Valid @RequestBody StatusRequest request) {
        return platform.advanceStatus(currentUser(authentication), orderId, request);
    }

    @PatchMapping("/orders/{orderId}/measurements")
    public OrderView recordMeasurements(
            Authentication authentication,
            @PathVariable Long orderId,
            @Valid @RequestBody MeasurementRequest request) {
        return platform.measurement(currentUser(authentication), orderId, request);
    }

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardView dashboard(Authentication authentication) {
        return platform.dashboard(currentUser(authentication));
    }

    @GetMapping("/admin/orders")
    @PreAuthorize("hasRole('ADMIN')")
    public PageView<OrderView> searchOrders(
            Authentication authentication,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return platform.search(
                currentUser(authentication), query, status, page, size, sort, direction);
    }

    @GetMapping("/admin/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserView> staffDirectory(Authentication authentication) {
        return platform.staffDirectory(currentUser(authentication));
    }

    @PostMapping("/admin/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public UserView createStaff(
            Authentication authentication, @Valid @RequestBody StaffRequest request) {
        return platform.createStaff(currentUser(authentication), request);
    }

    @DeleteMapping("/admin/staff/{staffId}")
    @PreAuthorize("hasRole('ADMIN')")
    public void removeStaff(Authentication authentication, @PathVariable Long staffId) {
        platform.removeStaff(currentUser(authentication), staffId);
    }

    @GetMapping("/admin/services")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServiceView> allServices() {
        return platform.serviceList(false);
    }

    @PostMapping("/admin/services")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceView createService(@Valid @RequestBody ServiceRequest request) {
        return platform.saveService(null, request);
    }

    @PutMapping("/admin/services/{serviceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceView updateService(
            @PathVariable Long serviceId, @Valid @RequestBody ServiceRequest request) {
        return platform.saveService(serviceId, request);
    }

    @PatchMapping("/admin/orders/{orderId}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderView assignStaff(
            Authentication authentication,
            @PathVariable Long orderId,
            @Valid @RequestBody AssignRequest request) {
        return platform.assign(currentUser(authentication), orderId, request);
    }

    private UserAccount currentUser(Authentication authentication) {
        return platform.current(authentication.getName());
    }
}
