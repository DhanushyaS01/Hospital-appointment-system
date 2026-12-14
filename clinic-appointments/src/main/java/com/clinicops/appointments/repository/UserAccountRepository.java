package com.clinicops.appointments.repository;

import com.clinicops.appointments.domain.UserAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @Query("""
            select u from UserAccount u
            join fetch u.clinic
            where lower(u.email) = lower(:email)
            """)
    Optional<UserAccount> findByEmailIgnoreCase(@Param("email") String email);

    boolean existsByEmailIgnoreCase(String email);
}
