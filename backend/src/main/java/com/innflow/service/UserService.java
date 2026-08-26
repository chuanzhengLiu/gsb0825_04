package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.entity.SysUser;
import com.innflow.repository.SysUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final SysUserRepository userRepository;
    private final AuthService authService;

    public UserService(SysUserRepository userRepository, AuthService authService) {
        this.userRepository = userRepository;
        this.authService = authService;
    }

    public List<SysUser> list() {
        return userRepository.findByActiveTrueOrderByIdAsc();
    }

    public List<SysUser> listCleaners() {
        return userRepository.findByRoleAndActiveTrueOrderByIdAsc("CLEANER");
    }

    @Transactional
    public SysUser create(SysUser user, String rawPassword) {
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw ApiException.badRequest("用户名不能为空");
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            throw ApiException.badRequest("密码至少 6 位");
        }
        if (!"MANAGER".equals(user.getRole()) && !"CLEANER".equals(user.getRole())) {
            throw ApiException.badRequest("角色无效");
        }
        userRepository.findByUsername(user.getUsername()).ifPresent(u -> {
            throw ApiException.conflict("用户名已存在: " + user.getUsername());
        });
        user.setPassword(authService.encodePassword(rawPassword));
        if (user.getActive() == null) {
            user.setActive(true);
        }
        return userRepository.save(user);
    }

    @Transactional
    public SysUser update(Long id, SysUser patch, String newPassword) {
        SysUser user = userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("员工不存在"));
        if (patch.getRealName() != null) {
            user.setRealName(patch.getRealName());
        }
        if (patch.getPhone() != null) {
            user.setPhone(patch.getPhone());
        }
        if (patch.getRole() != null && ("MANAGER".equals(patch.getRole()) || "CLEANER".equals(patch.getRole()))) {
            user.setRole(patch.getRole());
        }
        if (patch.getActive() != null) {
            user.setActive(patch.getActive());
        }
        if (newPassword != null && newPassword.length() >= 6) {
            user.setPassword(authService.encodePassword(newPassword));
        }
        return userRepository.save(user);
    }
}
