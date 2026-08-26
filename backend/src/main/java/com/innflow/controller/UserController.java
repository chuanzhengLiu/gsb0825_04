package com.innflow.controller;

import com.innflow.entity.SysUser;
import com.innflow.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<SysUser> list(HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return userService.list();
    }

    @GetMapping("/cleaners")
    public List<SysUser> cleaners() {
        return userService.listCleaners();
    }

    @PostMapping
    public SysUser create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        SysUser u = new SysUser();
        u.setUsername((String) body.get("username"));
        u.setRealName((String) body.get("realName"));
        u.setRole((String) body.getOrDefault("role", "CLEANER"));
        u.setPhone((String) body.get("phone"));
        return userService.create(u, (String) body.get("password"));
    }

    @PutMapping("/{id}")
    public SysUser update(@PathVariable Long id, @RequestBody Map<String, Object> body,
                          HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        SysUser patch = new SysUser();
        patch.setRealName((String) body.get("realName"));
        patch.setPhone((String) body.get("phone"));
        patch.setRole((String) body.get("role"));
        if (body.get("active") != null) {
            patch.setActive(Boolean.valueOf(body.get("active").toString()));
        }
        return userService.update(id, patch, (String) body.get("newPassword"));
    }
}
