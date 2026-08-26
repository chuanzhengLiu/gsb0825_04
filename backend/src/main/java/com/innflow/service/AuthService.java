package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.common.AuthUser;
import com.innflow.entity.SysUser;
import com.innflow.repository.SysUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private final SysUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** token -> 用户ID（轻量级会话存储，重启需重新登录） */
    private final Map<String, Long> tokenStore = new ConcurrentHashMap<>();

    public AuthService(SysUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> login(String username, String password) {
        SysUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.badRequest("用户名或密码错误"));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw ApiException.forbidden("账号已停用，请联系店长");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw ApiException.badRequest("用户名或密码错误");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenStore.put(token, user.getId());
        return Map.of(
                "token", token,
                "user", toAuthUser(user)
        );
    }

    public void logout(String token) {
        if (token != null) {
            tokenStore.remove(token);
        }
    }

    public AuthUser resolveToken(String token) {
        Long userId = tokenStore.get(token);
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId)
                .filter(u -> Boolean.TRUE.equals(u.getActive()))
                .map(this::toAuthUser)
                .orElse(null);
    }

    public SysUser getEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("用户不存在"));
    }

    public String encodePassword(String raw) {
        return passwordEncoder.encode(raw);
    }

    private AuthUser toAuthUser(SysUser user) {
        return new AuthUser(user.getId(), user.getUsername(), user.getRealName(), user.getRole());
    }
}
