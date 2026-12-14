package com.trungpd.eventticketplatform.identity.repository;

import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.entity.Role;
import com.trungpd.eventticketplatform.identity.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    interface UserSummaryView {
        Long getId();
        String getEmail();
        String getFullName();
    }

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByGoogleSubject(String googleSubject);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("SELECT DISTINCT u FROM User u WHERE :role MEMBER OF u.roles AND u.status = :status")
    List<User> findByRoleAndStatus(@Param("role") Role role, @Param("status") UserStatus status);

    @Query("SELECT DISTINCT u FROM User u JOIN u.roles role " +
            "WHERE role = :role AND u.managedByOrganizerId = :organizerId ORDER BY u.createdAt DESC")
    List<User> findAllByRoleAndManagedByOrganizerId(
            @Param("role") Role role,
            @Param("organizerId") Long organizerId);

    Optional<User> findByIdAndManagedByOrganizerId(Long id, Long managedByOrganizerId);

    @Query("SELECT u.id AS id, u.email AS email, u.fullName AS fullName FROM User u WHERE u.id IN :ids")
    List<UserSummaryView> findSummariesByIdIn(@Param("ids") Collection<Long> ids);

}
