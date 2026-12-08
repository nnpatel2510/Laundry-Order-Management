package com.nishantpatel.laundry.repo;
import com.nishantpatel.laundry.domain.LaundryService;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface LaundryServiceRepository extends JpaRepository<LaundryService, Long> {
    List<LaundryService> findAllByActiveTrueOrderByNameAsc();
}
