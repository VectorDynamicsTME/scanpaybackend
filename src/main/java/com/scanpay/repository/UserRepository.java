package com.scanpay.repository;

import com.scanpay.entity.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository  // Marks as repository component
public interface UserRepository extends JpaRepository<User, Long> {
    // Spring Data JPA automatically implements these methods

    // Find by phone number
    Optional<User> findByPhoneNumber(String phoneNumber);

    // Find by email
    Optional<User> findByEmail(String email);

    // Check if user exists
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsByEmail(String email);

    // Custom query with JPQL
    @Query("SELECT u FROM User u WHERE u.phoneNumber = :phone AND u.status = 'ACTIVE'")
    Optional<User> findActiveUserByPhone(@Param("phone") String phoneNumber);

    // Native SQL query
    @Query(value = "SELECT * FROM users WHERE DATE(created_at) = CURRENT_DATE",
            nativeQuery = true)
    List<User> findTodayRegisteredUsers();

    boolean existsByUsername(@NotBlank(message = "Username is required")
                             @Size(min = 3, max = 20, message = "Username must be 3-20 characters")
                             @Pattern(regexp = "^[a-zA-Z0-9._]+$", message = "Username can only contain letters, numbers, dots and underscores") String username);

    Optional<User> findByUsername(String username);
}