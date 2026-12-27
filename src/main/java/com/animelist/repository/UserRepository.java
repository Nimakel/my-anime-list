package com.animelist.repository;

import com.animelist.model.Role;
import com.animelist.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByLoginIgnoreCase(String login);

    /** Makes simultaneous changes of one user's list wait for each other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.login = :login")
    Optional<User> findByLoginForUpdate(String login);

    @Query("SELECT u FROM User u JOIN u.roles ur WHERE ur = :role")
    List<User> findAllByRole(Role role);
}
