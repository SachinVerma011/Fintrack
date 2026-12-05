
package com.expensetracker.repository;

import com.expensetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @org.springframework.data.jpa.repository.Lock(
        jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
    )
    @org.springframework.data.jpa.repository.Query(
        "SELECT u FROM User u WHERE u.id = :id"
    )
    Optional<User> findByIdForUpdate(
        @org.springframework.data.repository.query.Param("id")
        Long id
    );

    @org.springframework.data.jpa.repository.Lock(
        jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
    )
    @org.springframework.data.jpa.repository.Query(
        "SELECT u FROM User u WHERE u.email = :email"
    )
    Optional<User> findByEmailForUpdate(
        @org.springframework.data.repository.query.Param("email")
        String email
    );
}
