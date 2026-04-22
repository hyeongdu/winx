package com.lge.winx.account.user.persistence.adapter;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.account.user.persistence.repository.UserJpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserQueryAdapter implements UserQueryPort {

    private final UserJpaRepository userJpaRepository;

    @Override
    public Optional<User> findById(Long id) {
        return userJpaRepository.findById(id);
    }

    @Override
    public List<User> findAllById(Iterable<Long> ids) {
        return userJpaRepository.findAllById(ids);
    }

    @Override
    public List<Long> findIdsByNameContaining(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        return userJpaRepository.findIdsByNameContaining(keyword.trim());
    }

    @Override
    public List<Long> findIdsByNameOrDepartmentContaining(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        return userJpaRepository.findIdsByNameOrDepartmentContaining(keyword.trim());
    }

    @Override
    public List<Long> findIdsByName(String name) {
        if (name == null || name.isBlank()) {
            return List.of();
        }
        return userJpaRepository.findIdsByName(name.trim());
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userJpaRepository.findByEmail(email.trim());
    }

    @Override
    public Optional<User> findByUserCode(String userCode) {
        if (userCode == null || userCode.isBlank()) {
            return Optional.empty();
        }
        return userJpaRepository.findByUserCode(userCode.trim());
    }

    @Override
    public List<User> findByEmployeeNumberIn(Collection<String> employeeNumbers) {
        if (employeeNumbers == null || employeeNumbers.isEmpty()) {
            return List.of();
        }
        return userJpaRepository.findByEmployeeNumberIn(employeeNumbers);
    }
}
