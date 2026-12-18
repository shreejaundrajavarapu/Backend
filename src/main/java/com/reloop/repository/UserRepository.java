
package com.reloop.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "userRoles")
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
