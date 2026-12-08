package com.example.enterprise.domain.port;

import com.example.enterprise.domain.user.User;

import com.example.enterprise.domain.port.PageResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {
    User save(User user);
    Optional<User> findById(UUID id);
    Optional<User> findByUsername(String username);
    List<User> findAll();
    PageResult<User> findAll(int page, int size);
    long count();
    void deleteById(UUID id);
    boolean existsByUsername(String username);
}
