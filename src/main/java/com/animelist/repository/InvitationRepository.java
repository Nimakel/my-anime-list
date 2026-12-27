package com.animelist.repository;

import com.animelist.model.Invitation;
import com.animelist.model.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvitationRepository extends JpaRepository<Invitation, Long> {
    @Query("SELECT i FROM Invitation i "
            + "WHERE i.code = :code AND i.usedBy IS NULL AND i.expiresAt > :now")
    Optional<Invitation> findUsable(String code, Instant now);

    /** Locks the invitation so that two people cannot use it at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invitation i "
            + "WHERE i.code = :code AND i.usedBy IS NULL AND i.expiresAt > :now")
    Optional<Invitation> findUsableForUpdate(String code, Instant now);

    Optional<Invitation> findFirstByRoleAndUsedByIsNullAndExpiresAtAfter(
            Role.RoleName role, Instant now);

    List<Invitation> findAllByOrderByCreatedAtDesc();

    @Modifying
    @Query("DELETE FROM Invitation i WHERE i.id = :id AND i.usedBy IS NULL")
    void deleteUnused(Long id);
}
