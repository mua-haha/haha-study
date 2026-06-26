package com.exameditor.repository;

import com.exameditor.model.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("SELECT m FROM Message m WHERE m.user.id = :userId ORDER BY m.createdAt DESC")
    Page<Message> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.user.id = :userId AND LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY m.createdAt DESC")
    Page<Message> searchByUserIdAndKeyword(@Param("userId") Long userId, @Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.user.id = :userId AND m.type = :type ORDER BY m.createdAt DESC")
    Page<Message> findByUserIdAndType(@Param("userId") Long userId, @Param("type") String type, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.user.id = :userId AND m.read = :isRead ORDER BY m.createdAt DESC")
    Page<Message> findByUserIdAndRead(@Param("userId") Long userId, @Param("isRead") boolean isRead, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.user.id = :userId AND m.read = :isRead AND LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY m.createdAt DESC")
    Page<Message> searchByUserIdAndReadAndKeyword(@Param("userId") Long userId, @Param("isRead") boolean isRead, @Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.user.id = :userId AND m.type = :type AND LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY m.createdAt DESC")
    Page<Message> searchByUserIdAndTypeAndKeyword(@Param("userId") Long userId, @Param("type") String type, @Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.user.id = :userId AND m.type = :type AND m.read = :isRead AND LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY m.createdAt DESC")
    Page<Message> searchByAllFilters(@Param("userId") Long userId, @Param("type") String type, @Param("isRead") boolean isRead, @Param("keyword") String keyword, Pageable pageable);

    @Modifying
    @Query("UPDATE Message m SET m.read = true WHERE m.user.id = :userId AND m.id = :id")
    int markAsRead(@Param("userId") Long userId, @Param("id") Long id);

    @Modifying
    @Query("UPDATE Message m SET m.read = true WHERE m.user.id = :userId AND m.read = false")
    int markAllAsRead(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM Message m WHERE m.user.id = :userId AND m.id IN :ids")
    int deleteByIds(@Param("userId") Long userId, @Param("ids") java.util.List<Long> ids);

    @Query("SELECT COUNT(m) FROM Message m WHERE m.user.id = :userId AND m.read = false")
    long countUnread(@Param("userId") Long userId);

    // Tenant-filtered queries for admin
    @Query("SELECT m FROM Message m WHERE m.tenant.id = :tenantId ORDER BY m.createdAt DESC")
    Page<Message> findByTenantId(@Param("tenantId") Long tenantId, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.tenant.id = :tenantId AND LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY m.createdAt DESC")
    Page<Message> searchByTenantIdAndKeyword(@Param("tenantId") Long tenantId, @Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT m FROM Message m ORDER BY m.createdAt DESC")
    Page<Message> findAllMessages(Pageable pageable);

    @Query("SELECT m FROM Message m WHERE LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY m.createdAt DESC")
    Page<Message> searchAllByKeyword(@Param("keyword") String keyword, Pageable pageable);
}
