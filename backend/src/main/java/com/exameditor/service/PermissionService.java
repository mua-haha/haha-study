package com.exameditor.service;

import com.exameditor.repository.SysRolePermissionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class PermissionService {

    private final SysRolePermissionRepository rolePermRepo;
    private final ConcurrentHashMap<String, Set<String>> cache = new ConcurrentHashMap<>();

    public PermissionService(SysRolePermissionRepository rolePermRepo) {
        this.rolePermRepo = rolePermRepo;
    }

    public boolean hasPermission(String role, String permissionCode) {
        return getPermissions(role).contains(permissionCode);
    }

    public Set<String> getPermissions(String role) {
        return cache.computeIfAbsent(role, r ->
                rolePermRepo.findByRoleName(r).stream()
                        .map(rp -> rp.getPermissionCode())
                        .collect(Collectors.toSet())
        );
    }

    public void invalidateCache(String role) {
        cache.remove(role);
    }

    public void invalidateAll() {
        cache.clear();
    }

    public List<String> getAllRoles() {
        return List.of("SUPER_ADMIN", "TENANT_ADMIN", "USER");
    }
}
