package com.nishantpatel.laundry.service;

import com.nishantpatel.laundry.api.ApiDtos.AddressRequest;
import com.nishantpatel.laundry.api.ApiDtos.AddressView;
import com.nishantpatel.laundry.api.ApiDtos.AssignRequest;
import com.nishantpatel.laundry.api.ApiDtos.AuthResponse;
import com.nishantpatel.laundry.api.ApiDtos.CreateOrderRequest;
import com.nishantpatel.laundry.api.ApiDtos.DashboardView;
import com.nishantpatel.laundry.api.ApiDtos.DeliveryConfirmRequest;
import com.nishantpatel.laundry.api.ApiDtos.HistoryView;
import com.nishantpatel.laundry.api.ApiDtos.InvoiceView;
import com.nishantpatel.laundry.api.ApiDtos.ItemView;
import com.nishantpatel.laundry.api.ApiDtos.LoginRequest;
import com.nishantpatel.laundry.api.ApiDtos.MeasurementRequest;
import com.nishantpatel.laundry.api.ApiDtos.OrderLineRequest;
import com.nishantpatel.laundry.api.ApiDtos.OrderView;
import com.nishantpatel.laundry.api.ApiDtos.PageView;
import com.nishantpatel.laundry.api.ApiDtos.PaymentRequest;
import com.nishantpatel.laundry.api.ApiDtos.PaymentView;
import com.nishantpatel.laundry.api.ApiDtos.RegisterRequest;
import com.nishantpatel.laundry.api.ApiDtos.ServiceRequest;
import com.nishantpatel.laundry.api.ApiDtos.ServiceView;
import com.nishantpatel.laundry.api.ApiDtos.SlotView;
import com.nishantpatel.laundry.api.ApiDtos.StaffRequest;
import com.nishantpatel.laundry.api.ApiDtos.StatusRequest;
import com.nishantpatel.laundry.api.ApiDtos.UserView;
import com.nishantpatel.laundry.domain.CustomerAddress;
import com.nishantpatel.laundry.domain.Invoice;
import com.nishantpatel.laundry.domain.LaundryOrder;
import com.nishantpatel.laundry.domain.LaundryService;
import com.nishantpatel.laundry.domain.OrderItem;
import com.nishantpatel.laundry.domain.PaymentRecord;
import com.nishantpatel.laundry.domain.PickupSlot;
import com.nishantpatel.laundry.domain.StatusEvent;
import com.nishantpatel.laundry.domain.UserAccount;
import com.nishantpatel.laundry.repo.CustomerAddressRepository;
import com.nishantpatel.laundry.repo.InvoiceRepository;
import com.nishantpatel.laundry.repo.LaundryOrderRepository;
import com.nishantpatel.laundry.repo.LaundryServiceRepository;
import com.nishantpatel.laundry.repo.PaymentRecordRepository;
import com.nishantpatel.laundry.repo.PickupSlotRepository;
import com.nishantpatel.laundry.repo.StatusEventRepository;
import com.nishantpatel.laundry.repo.UserAccountRepository;
import com.nishantpatel.laundry.security.JwtService;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlatformService {
    private final UserAccountRepository users;
    private final LaundryServiceRepository services;
    private final CustomerAddressRepository addresses;
    private final PickupSlotRepository slots;
    private final LaundryOrderRepository orders;
    private final StatusEventRepository history;
    private final InvoiceRepository invoices;
    private final PaymentRecordRepository payments;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final SecureRandom random = new SecureRandom();
    public PlatformService(UserAccountRepository users, LaundryServiceRepository services,
        CustomerAddressRepository addresses, PickupSlotRepository slots,
        LaundryOrderRepository orders, StatusEventRepository history, InvoiceRepository invoices,
        PaymentRecordRepository payments, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.services = services;
        this.addresses = addresses;
        this.slots = slots;
        this.orders = orders;
        this.history = history;
        this.invoices = invoices;
        this.payments = payments;
        this.encoder = encoder;
        this.jwt = jwt;
    }
    private ResponseStatusException missing(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
    public UserAccount current(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> missing("User"));
    }
    private UserAccount requireUser(Long id) {
        return users.findById(id).orElseThrow(() -> missing("User"));
    }
    private LaundryOrder requireOrder(Long id) {
        return orders.findById(id).orElseThrow(() -> missing("Order"));
    }
    private void role(UserAccount u, String... allowed) {
        if (Arrays.stream(allowed).noneMatch(x -> x.equals(u.getRole())))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You do not have permission to perform this action");
    }

    // Account registration, sign-in, and staff access.
    @Transactional
    public AuthResponse register(RegisterRequest r) {
        if (users.existsByEmailIgnoreCase(r.email()))
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "An account with this email already exists");
        UserAccount u = users.save(
            new UserAccount(r.fullName().trim(), r.email().trim().toLowerCase(Locale.ROOT),
                r.phone(), encoder.encode(r.password()), "CUSTOMER"));
        return new AuthResponse(jwt.issue(u), userView(u));
    }
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        UserAccount u = users.findByEmailIgnoreCase(r.email()).orElseThrow(
            ()
                -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Email or password is incorrect"));
        if (!u.isActive() || !encoder.matches(r.password(), u.getPasswordHash()))
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
        return new AuthResponse(jwt.issue(u), userView(u));
    }
    public UserView userView(UserAccount u) {
        return new UserView(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole());
    }
    @Transactional(readOnly = true)
    public List<UserView> staffDirectory(UserAccount actor) {
        role(actor, "ADMIN");
        return users.findAll()
            .stream()
            .filter(u
                -> List.of("DELIVERY_STAFF", "LAUNDRY_STAFF").contains(u.getRole()) && u.isActive())
            .map(this::userView)
            .toList();
    }

    @Transactional
    public UserView createStaff(UserAccount actor, StaffRequest request) {
        role(actor, "ADMIN");
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "An account with this email already exists");
        }

        UserAccount staff = new UserAccount(
            request.fullName().trim(),
            email,
            request.phone(),
            encoder.encode(request.password()),
            request.role());
        return userView(users.save(staff));
    }

    @Transactional
    public void removeStaff(UserAccount actor, Long staffId) {
        role(actor, "ADMIN");
        UserAccount staff = requireUser(staffId);
        if (!List.of("DELIVERY_STAFF", "LAUNDRY_STAFF").contains(staff.getRole())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Only staff accounts can be removed");
        }
        staff.setActive(false);
        users.save(staff);
    }

    // Laundry services and their customer-facing prices.
    @Transactional(readOnly = true)
    public List<ServiceView> serviceList(boolean activeOnly) {
        return (activeOnly ? services.findAllByActiveTrueOrderByNameAsc()
                           : services.findAll(Sort.by("name")))
            .stream()
            .map(this::serviceView)
            .toList();
    }
    @Transactional
    public ServiceView saveService(Long id, ServiceRequest r) {
        LaundryService s = id == null ? new LaundryService()
                                      : services.findById(id).orElseThrow(() -> missing("Service"));
        s.setName(r.name().trim());
        s.setDescription(r.description());
        s.setUnit(r.unit());
        s.setPrice(r.price());
        if (r.active() != null)
            s.setActive(r.active());
        return serviceView(services.save(s));
    }
    private ServiceView serviceView(LaundryService s) {
        return new ServiceView(
            s.getId(), s.getName(), s.getDescription(), s.getUnit(), s.getPrice(), s.isActive());
    }

    // Customer addresses and pickup-slot availability.
    @Transactional(readOnly = true)
    public List<AddressView> addressList(UserAccount u) {
        role(u, "CUSTOMER", "ADMIN");
        return addresses.findAllByCustomerIdOrderByIdDesc(u.getId())
            .stream()
            .map(this::addressView)
            .toList();
    }
    @Transactional
    public AddressView addAddress(UserAccount u, AddressRequest r) {
        role(u, "CUSTOMER");
        CustomerAddress a = new CustomerAddress();
        a.setCustomer(u);
        a.setLabel(r.label().trim());
        a.setLine1(r.line1().trim());
        a.setLine2(r.line2());
        a.setCity(r.city().trim());
        a.setPostalCode(r.postalCode().trim());
        a.setInstructions(r.instructions());
        return addressView(addresses.save(a));
    }
    private AddressView addressView(CustomerAddress a) {
        return new AddressView(a.getId(), a.getLabel(), a.getLine1(), a.getLine2(), a.getCity(),
            a.getPostalCode(), a.getInstructions());
    }
    @Transactional
    public List<SlotView> slotList() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        Set<LocalDateTime> knownStarts = slots.findAll().stream()
            .map(PickupSlot::getStartsAt)
            .collect(java.util.stream.Collectors.toSet());

        List<LocalTime> pickupTimes = List.of(LocalTime.of(9, 0), LocalTime.of(13, 0), LocalTime.of(16, 0));
        for (int dayOffset = 0; dayOffset <= 4; dayOffset++) {
            LocalDate pickupDate = today.plusDays(dayOffset);
            for (LocalTime pickupTime : pickupTimes) {
                LocalDateTime startsAt = pickupDate.atTime(pickupTime);
                if (!startsAt.isAfter(now) || !knownStarts.add(startsAt)) {
                    continue;
                }
                PickupSlot slot = new PickupSlot();
                slot.setStartsAt(startsAt);
                slot.setEndsAt(startsAt.plusHours(2));
                slot.setCapacity(20);
                slot.setActive(true);
                slots.save(slot);
            }
        }

        LocalDateTime responseTime = LocalDateTime.now();
        return slots.findAllByActiveTrueOrderByStartsAtAsc().stream()
            .filter(slot -> slot.getStartsAt().isAfter(responseTime))
            .map(slot -> {
                int booked =
                    (int) orders.countByPickupSlotIdAndStatusNotIn(slot.getId(), List.of("CANCELLED"));
                return new SlotView(slot.getId(), slot.getStartsAt(), slot.getEndsAt(),
                    slot.getCapacity(), Math.max(0, slot.getCapacity() - booked));
            })
            .toList();
    }

    // Order placement and customer order history.
    @Transactional
    public OrderView createOrder(UserAccount customer, CreateOrderRequest r) {
        role(customer, "CUSTOMER");
        CustomerAddress a = addresses.findByIdAndCustomerId(r.addressId(), customer.getId())
                                .orElseThrow(() -> missing("Address"));
        PickupSlot slot = slots.findById(r.pickupSlotId())
                              .filter(PickupSlot::isActive)
                              .orElseThrow(() -> missing("Pickup slot"));
        if (slot.getStartsAt().isBefore(LocalDateTime.now()))
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Choose a future pickup slot");
        if (orders.countByPickupSlotIdAndStatusNotIn(slot.getId(), List.of("CANCELLED"))
            >= slot.getCapacity())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That pickup slot is full");
        LaundryOrder o = new LaundryOrder();
        o.setCustomer(customer);
        o.setAddress(a);
        o.setPickupSlot(slot);
        o.setOrderCode(
            "LAU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        o.setNotes(r.notes());
        BigDecimal total = BigDecimal.ZERO;
        for (OrderLineRequest line : r.items()) {
            LaundryService svc = services.findById(line.serviceId())
                                     .filter(LaundryService::isActive)
                                     .orElseThrow(() -> missing("Service"));
            OrderItem item = new OrderItem();
            item.setOrder(o);
            item.setService(svc);
            item.setServiceName(svc.getName());
            item.setGarmentType(line.garmentType().trim());
            item.setQuantity(line.quantity());
            item.setUnitPrice(svc.getPrice());
            o.getItems().add(item);
            total = total.add(svc.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
        }
        o.setEstimatedTotal(total.setScale(2, RoundingMode.HALF_UP));
        orders.save(o);
        history.save(new StatusEvent(o, null, "PENDING", customer, "Order placed"));
        return orderView(o, customer);
    }
    @Transactional(readOnly = true)
    public List<OrderView> customerOrders(UserAccount customer) {
        role(customer, "CUSTOMER", "ADMIN");
        return orders.findAllByCustomerIdOrderByCreatedAtDesc(customer.getId())
            .stream()
            .map(o -> orderView(o, customer))
            .toList();
    }
    @Transactional(readOnly = true)
    public OrderView customerOrder(UserAccount viewer, Long id) {
        LaundryOrder o = requireOrder(id);
        if (!o.getCustomer().getId().equals(viewer.getId()) && !"ADMIN".equals(viewer.getRole()))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You can only view your own order");
        return orderView(o, viewer);
    }
    @Transactional(readOnly = true)
    public List<HistoryView> orderHistory(UserAccount viewer, Long id) {
        LaundryOrder o = requireOrder(id);
        if (!o.getCustomer().getId().equals(viewer.getId()) && !"ADMIN".equals(viewer.getRole())
            && !assigned(o, viewer))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view this order");
        return history.findAllByOrderIdOrderByChangedAtAsc(id)
            .stream()
            .map(h
                -> new HistoryView(h.getFromStatus(), h.getToStatus(),
                    h.getChangedBy().getFullName(), h.getNote(), h.getChangedAt()))
            .toList();
    }
    private boolean assigned(LaundryOrder o, UserAccount u) {
        return is(o.getPickupStaff(), u) || is(o.getLaundryStaff(), u)
            || is(o.getDeliveryStaff(), u);
    }
    private boolean is(UserAccount a, UserAccount b) {
        return a != null && a.getId().equals(b.getId());
    }

    // Staff assignment, order measurements, and status changes.
    @Transactional
    public OrderView assign(UserAccount actor, Long id, AssignRequest r) {
        role(actor, "ADMIN");
        LaundryOrder o = requireOrder(id);
        if (r.pickupStaffId() != null)
            o.setPickupStaff(withRole(r.pickupStaffId(), "DELIVERY_STAFF"));
        if (r.laundryStaffId() != null)
            o.setLaundryStaff(withRole(r.laundryStaffId(), "LAUNDRY_STAFF"));
        if (r.deliveryStaffId() != null)
            o.setDeliveryStaff(withRole(r.deliveryStaffId(), "DELIVERY_STAFF"));
        if ("PENDING".equals(o.getStatus()) && o.getPickupStaff() != null) {
            advance(o, "PICKUP_ASSIGNED", actor, "Pickup assigned");
        }
        return orderView(o, actor);
    }
    private UserAccount withRole(Long id, String expected) {
        UserAccount u = requireUser(id);
        if (!u.isActive())
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Inactive staff accounts cannot be assigned to orders");
        if (!expected.equals(u.getRole()))
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Selected staff account must have role " + expected);
        return u;
    }
    @Transactional
    public OrderView measurement(UserAccount actor, Long id, MeasurementRequest r) {
        role(actor, "LAUNDRY_STAFF", "DELIVERY_STAFF", "ADMIN");
        LaundryOrder o = requireOrder(id);
        if ("LAUNDRY_STAFF".equals(actor.getRole()) && !is(o.getLaundryStaff(), actor))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "This order is not assigned to you");
        if ("DELIVERY_STAFF".equals(actor.getRole()) && !is(o.getPickupStaff(), actor))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "This pickup is not assigned to you");
        if (!List.of("COLLECTED", "PROCESSING").contains(o.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Measurements can only be recorded after collection and before ready");
        if (r.actualWeightKg() != null)
            o.setActualWeightKg(r.actualWeightKg());
        if (r.actualItemCount() != null)
            o.setActualItemCount(r.actualItemCount());
        return orderView(o, actor);
    }
    @Transactional
    public OrderView advanceStatus(UserAccount actor, Long id, StatusRequest r) {
        LaundryOrder o = requireOrder(id);
        if (!assigned(o, actor) && !"ADMIN".equals(actor.getRole()))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "This order is not assigned to you");
        if (!OrderRules.mayAdvance(o.getStatus(), r.status(), actor.getRole()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Invalid status transition from " + o.getStatus() + " to " + r.status());
        if ("READY".equals(r.status()))
            createInvoice(o);
        advance(o, r.status(), actor, r.note());
        if ("OUT_FOR_DELIVERY".equals(r.status()))
            o.setDeliveryOtp(String.format("%06d", random.nextInt(1_000_000)));
        return orderView(o, actor);
    }
    private void advance(LaundryOrder o, String to, UserAccount actor, String note) {
        String from = o.getStatus();
        o.setStatus(to);
        orders.save(o);
        history.save(new StatusEvent(o, from, to, actor, note));
    }
    private Invoice createInvoice(LaundryOrder o) {
        return invoices.findByOrderId(o.getId()).orElseGet(() -> {
            BigDecimal estimated =
                o.getItems()
                    .stream()
                    .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            int requested = o.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
            BigDecimal subtotal =
                OrderRules.scaleForActualCount(estimated, requested, o.getActualItemCount());
            BigDecimal tax = OrderRules.tax(subtotal);
            return invoices.save(
                new Invoice(o, "INV-" + o.getOrderCode(), subtotal, tax, subtotal.add(tax)));
        });
    }

    // Delivery confirmation, invoices, and payments.
    @Transactional
    public OrderView confirmDelivery(UserAccount customer, Long id, DeliveryConfirmRequest r) {
        role(customer, "CUSTOMER");
        LaundryOrder o = requireOrder(id);
        if (!o.getCustomer().getId().equals(customer.getId()))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You can only confirm your own delivery");
        if (!"OUT_FOR_DELIVERY".equals(o.getStatus()))
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This order is not out for delivery");
        if (o.getDeliveryOtp() == null
            || !MessageDigest.isEqual(
                o.getDeliveryOtp().getBytes(StandardCharsets.UTF_8),
                r.otp().getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery code is incorrect");
        o.setDeliveryOtp(null);
        advance(o, "DELIVERED", customer, "Delivery confirmed by customer");
        return orderView(o, customer);
    }
    @Transactional(readOnly = true)
    public InvoiceView invoice(UserAccount viewer, Long id) {
        LaundryOrder o = requireOrder(id);
        if (!o.getCustomer().getId().equals(viewer.getId()) && !"ADMIN".equals(viewer.getRole())
            && !assigned(o, viewer))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view this invoice");
        Invoice i = invoices.findByOrderId(id).orElseThrow(() -> missing("Invoice"));
        return new InvoiceView(i.getInvoiceNumber(), o.getOrderCode(), i.getSubtotal(), i.getTax(),
            i.getTotal(), i.getIssuedAt(), o.getItems().stream().map(this::itemView).toList());
    }
    @Transactional
    public PaymentView pay(UserAccount customer, Long id, PaymentRequest r) {
        LaundryOrder o = requireOrder(id);
        if (!o.getCustomer().getId().equals(customer.getId())
            && !"ADMIN".equals(customer.getRole()))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You can only pay your own order");
        Invoice i = invoices.findByOrderId(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.CONFLICT, "Invoice is not ready yet"));
        if (payments.findAllByOrderIdOrderByCreatedAtDesc(id).stream().anyMatch(
                p -> "PAID".equals(p.getStatus())))
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This invoice has already been paid");
        String method = r.method().toUpperCase(Locale.ROOT);
        if (!Set.of("CARD", "UPI", "CASH").contains(method))
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Payment method must be CARD, UPI, or CASH");
        PaymentRecord p = payments.save(new PaymentRecord(o, i.getTotal(), method, "PAID",
            "RCT-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT)));
        return paymentView(p);
    }
    @Transactional(readOnly = true)
    public List<PaymentView> receipts(UserAccount viewer, Long id) {
        LaundryOrder o = requireOrder(id);
        if (!o.getCustomer().getId().equals(viewer.getId()) && !"ADMIN".equals(viewer.getRole()))
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You cannot view these receipts");
        return payments.findAllByOrderIdOrderByCreatedAtDesc(id)
            .stream()
            .map(this::paymentView)
            .toList();
    }
    private PaymentView paymentView(PaymentRecord p) {
        return new PaymentView(p.getReceiptNumber(), p.getOrder().getOrderCode(), p.getAmount(),
            p.getMethod(), p.getStatus(), p.getPaidAt());
    }

    // Administrative order search and dashboard summaries.
    @Transactional(readOnly = true)
    public PageView<OrderView> search(UserAccount actor, String query, String status, int page,
        int size, String sort, String direction) {
        role(actor, "ADMIN");
        int safePage = Math.max(0, page), safeSize = Math.min(100, Math.max(1, size));
        Set<String> allowed = Set.of("createdAt", "estimatedTotal", "status", "orderCode");
        String sortField = allowed.contains(sort) ? sort : "createdAt";
        Sort s =
            Sort.by("desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC,
                sortField);
        Specification<LaundryOrder> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (status != null && !status.isBlank())
                ps.add(cb.equal(root.get("status"), status.toUpperCase(Locale.ROOT)));
            if (query != null && !query.isBlank()) {
                String like = "%" + query.toLowerCase(Locale.ROOT) + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("orderCode")), like),
                    cb.like(cb.lower(root.join("customer").get("fullName")), like),
                    cb.like(cb.lower(root.join("customer").get("email")), like)));
            }
            return cb.and(ps.toArray(Predicate[] ::new));
        };
        Page<LaundryOrder> p = orders.findAll(spec, PageRequest.of(safePage, safeSize, s));
        return new PageView<>(p.getContent().stream().map(o -> orderView(o, actor)).toList(),
            p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
    @Transactional(readOnly = true)
    public List<OrderView> staffOrders(UserAccount actor) {
        role(actor, "LAUNDRY_STAFF", "DELIVERY_STAFF", "ADMIN");
        if ("ADMIN".equals(actor.getRole()))
            return orders.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(o -> orderView(o, actor))
                .toList();
        return orders
            .findAllByPickupStaffIdOrLaundryStaffIdOrDeliveryStaffIdOrderByCreatedAtDesc(
                actor.getId(), actor.getId(), actor.getId())
            .stream()
            .map(o -> orderView(o, actor))
            .toList();
    }
    @Transactional(readOnly = true)
    public DashboardView dashboard(UserAccount actor) {
        role(actor, "ADMIN");
        List<LaundryOrder> all = orders.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        BigDecimal revenue = payments.findAll()
                                 .stream()
                                 .filter(p -> "PAID".equals(p.getStatus()))
                                 .map(PaymentRecord::getAmount)
                                 .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardView(all.size(), orders.countByStatus("PENDING"),
            orders.countByStatus("PROCESSING"), orders.countByStatus("READY"), revenue,
            all.stream().limit(8).map(o -> orderView(o, actor)).toList());
    }

    // Convert stored orders and order lines into API response records.
    @Transactional(readOnly = true)
    public OrderView orderView(LaundryOrder o, UserAccount viewer) {
        return new OrderView(o.getId(), o.getOrderCode(), o.getStatus(), o.getEstimatedTotal(),
            o.getActualWeightKg(), o.getActualItemCount(), o.getNotes(), o.getCreatedAt(),
            o.getPickupSlot().getStartsAt(), addressView(o.getAddress()),
            o.getPickupStaff() == null ? null : o.getPickupStaff().getId(),
            o.getPickupStaff() == null ? null : o.getPickupStaff().getFullName(),
            o.getLaundryStaff() == null ? null : o.getLaundryStaff().getId(),
            o.getLaundryStaff() == null ? null : o.getLaundryStaff().getFullName(),
            o.getDeliveryStaff() == null ? null : o.getDeliveryStaff().getId(),
            o.getDeliveryStaff() == null ? null : o.getDeliveryStaff().getFullName(),
            (o.getCustomer().getId().equals(viewer.getId()) || "ADMIN".equals(viewer.getRole()))
                ? o.getDeliveryOtp()
                : null,
            o.getItems().stream().map(this::itemView).toList());
    }
    private ItemView itemView(OrderItem i) {
        return new ItemView(i.getId(), i.getService().getId(), i.getServiceName(),
            i.getGarmentType(), i.getQuantity(), i.getUnitPrice(),
            i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())));
    }
}
