package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.Role;
import com.trungpd.eventticketprocess.domain.User;
import com.trungpd.eventticketprocess.domain.UserStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);

    @Query("SELECT DISTINCT u FROM User u JOIN u.roles r WHERE r = :role AND u.status = :status")
    List<User> findByRoleAndStatus(@Param("role") Role role, @Param("status") UserStatus status);
}
