package com.nishantpatel.laundry.repo;
import com.nishantpatel.laundry.domain.PickupSlot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PickupSlotRepository extends JpaRepository<PickupSlot, Long> {
    List<PickupSlot> findAllByActiveTrueOrderByStartsAtAsc();
}
