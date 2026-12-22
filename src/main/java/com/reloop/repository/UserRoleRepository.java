package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.Role;
import com.reloop.entity.UserRole;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    List<UserRole> findByUser_Id(Long userId);

    List<UserRole> findByRole(Role role);
}