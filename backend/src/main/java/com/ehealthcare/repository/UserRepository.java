package com.ehealthcare.repository;

import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Spring Data JPA writes the SQL for these methods from their names.
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRole(Role role);

    Optional<User> findByIdAndRole(Long id, Role role);
}
