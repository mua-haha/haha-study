package com.exameditor.service;

import com.exameditor.model.Message;
import com.exameditor.model.User;
import com.exameditor.model.Tenant;
import com.exameditor.repository.MessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messageRepository;

    public MessageService(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    public Page<Message> search(Long userId, String role, Long tenantId, String keyword, String type, Boolean isRead, int page, int size) {
        var pageable = PageRequest.of(page, Math.min(size, 100));

        if ("SUPER_ADMIN".equals(role)) {
            return searchAll(keyword, type, isRead, pageable);
        }
        if ("TENANT_ADMIN".equals(role) && tenantId != null) {
            return searchByTenant(tenantId, keyword, type, isRead, pageable);
        }
        return searchByUser(userId, keyword, type, isRead, pageable);
    }

    private Page<Message> searchAll(String keyword, String type, Boolean isRead, PageRequest pageable) {
        Page<Message> result;
        if (keyword != null && !keyword.isEmpty()) {
            result = messageRepository.searchAllByKeyword(keyword, pageable);
        } else {
            result = messageRepository.findAllMessages(pageable);
        }
        return applyFilters(result, type, isRead, pageable);
    }

    private Page<Message> searchByTenant(Long tenantId, String keyword, String type, Boolean isRead, PageRequest pageable) {
        Page<Message> result;
        if (keyword != null && !keyword.isEmpty()) {
            result = messageRepository.searchByTenantIdAndKeyword(tenantId, keyword, pageable);
        } else {
            result = messageRepository.findByTenantId(tenantId, pageable);
        }
        return applyFilters(result, type, isRead, pageable);
    }

    private Page<Message> searchByUser(Long userId, String keyword, String type, Boolean isRead, PageRequest pageable) {
        Page<Message> result;
        if (keyword != null && !keyword.isEmpty()) {
            if (type != null && !type.isEmpty() && isRead != null) {
                result = messageRepository.searchByAllFilters(userId, type, isRead, keyword, pageable);
            } else if (type != null && !type.isEmpty()) {
                result = messageRepository.searchByUserIdAndTypeAndKeyword(userId, type, keyword, pageable);
            } else if (isRead != null) {
                result = messageRepository.searchByUserIdAndReadAndKeyword(userId, isRead, keyword, pageable);
            } else {
                result = messageRepository.searchByUserIdAndKeyword(userId, keyword, pageable);
            }
        } else {
            if (type != null && !type.isEmpty()) {
                result = messageRepository.findByUserIdAndType(userId, type, pageable);
            } else if (isRead != null) {
                result = messageRepository.findByUserIdAndRead(userId, isRead, pageable);
            } else {
                result = messageRepository.findByUserId(userId, pageable);
            }
        }
        return result;
    }

    private Page<Message> applyFilters(Page<Message> page, String type, Boolean isRead, PageRequest pageable) {
        if (type == null && isRead == null) return page;

        var filtered = page.getContent().stream().filter(m -> {
            if (type != null && !type.isEmpty() && !type.equals(m.getType())) return false;
            if (isRead != null && isRead != m.isRead()) return false;
            return true;
        }).toList();

        return new PageImpl<>(filtered, pageable, filtered.size());
    }

    public long countUnread(Long userId) {
        return messageRepository.countUnread(userId);
    }

    @Transactional
    public void markAsRead(Long userId, Long id) {
        messageRepository.markAsRead(userId, id);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        messageRepository.markAllAsRead(userId);
    }

    @Transactional
    public void deleteByIds(Long userId, List<Long> ids) {
        messageRepository.deleteByIds(userId, ids);
    }

    @Transactional
    public Message createMessage(User user, Tenant tenant, String type, String title, String content, String refType, Long refId) {
        var msg = new Message();
        msg.setUser(user);
        msg.setTenant(tenant);
        msg.setType(type);
        msg.setTitle(title);
        msg.setContent(content);
        msg.setRefType(refType);
        msg.setRefId(refId);
        return messageRepository.save(msg);
    }
}
