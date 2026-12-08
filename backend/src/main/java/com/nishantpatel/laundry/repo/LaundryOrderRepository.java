package com.nishantpatel.laundry.repo;
import com.nishantpatel.laundry.domain.LaundryOrder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface LaundryOrderRepository
    extends JpaRepository<LaundryOrder, Long>, JpaSpecificationExecutor<LaundryOrder> {
    Optional<LaundryOrder> findByIdAndCustomerId(Long id, Long customerId);
    List<LaundryOrder> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<LaundryOrder> findAllByPickupStaffIdOrLaundryStaffIdOrDeliveryStaffIdOrderByCreatedAtDesc(
        Long pickupId, Long laundryId, Long deliveryId);
    long countByStatus(String status);
    long countByPickupSlotIdAndStatusNotIn(Long slotId, java.util.Collection<String> statuses);
}
