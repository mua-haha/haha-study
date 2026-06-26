package com.exameditor.service;

import com.exameditor.model.Tenant;
import com.exameditor.model.User;
import com.exameditor.repository.TenantRepository;
import com.exameditor.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;

    public TenantService(TenantRepository tenantRepository, UserRepository userRepository) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
    }

    public List<Tenant> list() {
        return tenantRepository.findAll();
    }

    public Tenant findById(Long id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("租户不存在"));
    }

    @Transactional
    public Tenant create(String name, String code) {
        if (tenantRepository.existsByCode(code)) {
            throw new RuntimeException("租户编码已存在");
        }
        return tenantRepository.save(new Tenant(name, code));
    }

    @Transactional
    public Tenant update(Long id, String name) {
        var tenant = findById(id);
        tenant.setName(name);
        return tenantRepository.save(tenant);
    }

    @Transactional
    public void delete(Long id) {
        long userCount = userRepository.countByTenantId(id);
        if (userCount > 0) {
            throw new RuntimeException("无法删除存在用户的租户");
        }
        tenantRepository.deleteById(id);
    }

    public List<User> listUsers(Long tenantId) {
        return userRepository.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }
}
