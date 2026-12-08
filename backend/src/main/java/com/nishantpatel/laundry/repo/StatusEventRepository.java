package com.nishantpatel.laundry.repo;
import com.nishantpatel.laundry.domain.StatusEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StatusEventRepository extends JpaRepository<StatusEvent, Long> {
    List<StatusEvent> findAllByOrderIdOrderByChangedAtAsc(Long orderId);
}
