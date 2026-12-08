package com.nishantpatel.laundry.repo;
import com.nishantpatel.laundry.domain.PaymentRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {
    List<PaymentRecord> findAllByOrderIdOrderByCreatedAtDesc(Long orderId);
}
