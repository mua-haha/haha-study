package com.exameditor.service;

import com.exameditor.model.OperationLog;
import com.exameditor.repository.OperationLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperationLogService {

    private static final Logger log = LoggerFactory.getLogger(OperationLogService.class);

    private final OperationLogRepository repository;

    public OperationLogService(OperationLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void log(Long userId, String username, String action, String targetType, Long targetId, String detail, HttpServletRequest request, Long tenantId) {
        String ip = request != null ? request.getRemoteAddr() : "unknown";
        var logEntry = new OperationLog(userId, username, action, targetType, targetId, detail, ip, tenantId);
        repository.save(logEntry);
    }

    public Page<OperationLog> list(Pageable pageable) {
        return repository.findByOrderByCreatedAtDesc(pageable);
    }

    public Page<OperationLog> listFiltered(Pageable pageable, String role, Long userId, Long tenantId, String action, String username) {
        if ("SUPER_ADMIN".equals(role)) {
            return repository.searchAll(action, username, pageable);
        }
        if ("TENANT_ADMIN".equals(role) && tenantId != null) {
            return repository.searchByTenant(tenantId, action, username, pageable);
        }
        // USER: only own logs
        return repository.searchByUser(userId, action, username, pageable);
    }
}
