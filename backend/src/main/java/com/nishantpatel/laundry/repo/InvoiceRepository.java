package com.nishantpatel.laundry.repo;
import com.nishantpatel.laundry.domain.Invoice;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByOrderId(Long orderId);
}
