package com.nishantpatel.laundry.api;

import com.nishantpatel.laundry.api.ApiDtos.AddressRequest;
import com.nishantpatel.laundry.api.ApiDtos.AddressView;
import com.nishantpatel.laundry.api.ApiDtos.CreateOrderRequest;
import com.nishantpatel.laundry.api.ApiDtos.DeliveryConfirmRequest;
import com.nishantpatel.laundry.api.ApiDtos.HistoryView;
import com.nishantpatel.laundry.api.ApiDtos.InvoiceView;
import com.nishantpatel.laundry.api.ApiDtos.OrderView;
import com.nishantpatel.laundry.api.ApiDtos.PaymentRequest;
import com.nishantpatel.laundry.api.ApiDtos.PaymentView;
import com.nishantpatel.laundry.api.ApiDtos.ServiceView;
import com.nishantpatel.laundry.api.ApiDtos.SlotView;
import com.nishantpatel.laundry.domain.UserAccount;
import com.nishantpatel.laundry.service.PlatformService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Customer-facing catalogue, booking, order, and payment endpoints. */
@RestController
@RequestMapping("/api")
public class CustomerController {

    private final PlatformService platform;

    public CustomerController(PlatformService platform) {
        this.platform = platform;
    }

    @GetMapping("/services")
    public List<ServiceView> services() {
        return platform.serviceList(true);
    }

    @GetMapping("/pickup-slots")
    public List<SlotView> pickupSlots() {
        return platform.slotList();
    }

    @GetMapping("/addresses")
    public List<AddressView> addresses(Authentication authentication) {
        return platform.addressList(currentUser(authentication));
    }

    @PostMapping("/addresses")
    public AddressView addAddress(
            Authentication authentication, @Valid @RequestBody AddressRequest request) {
        return platform.addAddress(currentUser(authentication), request);
    }

    @PostMapping("/orders")
    public OrderView createOrder(
            Authentication authentication, @Valid @RequestBody CreateOrderRequest request) {
        return platform.createOrder(currentUser(authentication), request);
    }

    @GetMapping("/orders")
    public List<OrderView> orders(Authentication authentication) {
        return platform.customerOrders(currentUser(authentication));
    }

    @GetMapping("/orders/{orderId}")
    public OrderView order(
            Authentication authentication, @PathVariable Long orderId) {
        return platform.customerOrder(currentUser(authentication), orderId);
    }

    @GetMapping("/orders/{orderId}/history")
    public List<HistoryView> orderHistory(
            Authentication authentication, @PathVariable Long orderId) {
        return platform.orderHistory(currentUser(authentication), orderId);
    }

    @GetMapping("/orders/{orderId}/invoice")
    public InvoiceView invoice(
            Authentication authentication, @PathVariable Long orderId) {
        return platform.invoice(currentUser(authentication), orderId);
    }

    @PostMapping("/orders/{orderId}/payments")
    public PaymentView pay(
            Authentication authentication,
            @PathVariable Long orderId,
            @Valid @RequestBody PaymentRequest request) {
        return platform.pay(currentUser(authentication), orderId, request);
    }

    @GetMapping("/orders/{orderId}/payments")
    public List<PaymentView> receipts(
            Authentication authentication, @PathVariable Long orderId) {
        return platform.receipts(currentUser(authentication), orderId);
    }

    @PostMapping("/orders/{orderId}/delivery/confirm")
    public OrderView confirmDelivery(
            Authentication authentication,
            @PathVariable Long orderId,
            @Valid @RequestBody DeliveryConfirmRequest request) {
        return platform.confirmDelivery(currentUser(authentication), orderId, request);
    }

    private UserAccount currentUser(Authentication authentication) {
        return platform.current(authentication.getName());
    }
}
