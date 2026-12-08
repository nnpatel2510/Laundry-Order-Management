package com.nishantpatel.laundry.repo;
import com.nishantpatel.laundry.domain.UserAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    List<UserAccount> findAllByRoleAndActiveTrue(String role);
    boolean existsByEmailIgnoreCase(String email);
}
