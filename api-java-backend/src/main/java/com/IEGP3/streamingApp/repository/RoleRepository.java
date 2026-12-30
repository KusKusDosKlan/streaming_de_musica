package com.IEGP3.streamingApp.repository;

import com.IEGP3.streamingApp.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
  Role findByName(String name);
}
