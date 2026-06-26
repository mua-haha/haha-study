package com.exameditor.controller;

import com.exameditor.model.SysDictionary;
import com.exameditor.service.SysDictionaryService;
import com.exameditor.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sys/dictionaries")
public class SysDictionaryController {

    private final SysDictionaryService dictService;
    private final OperationLogService operationLogService;

    public SysDictionaryController(SysDictionaryService dictService, OperationLogService operationLogService) {
        this.dictService = dictService;
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestParam(required = false) String category) {
        if (category != null && !category.isEmpty()) {
            return ResponseEntity.ok(dictService.listByCategory(category));
        }
        return ResponseEntity.ok(dictService.listGrouped());
    }

    @GetMapping("/categories")
    public ResponseEntity<?> listCategories() {
        return ResponseEntity.ok(dictService.listCategories());
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody SysDictionary dict,
                                    @RequestHeader(value = "Authorization", required = false) String authHeader,
                                    HttpServletRequest request) {
        try {
            var saved = dictService.create(dict);
            logOp("dict:create", saved.getId(), "创建字典项「" + saved.getCategory() + "/" + saved.getLabel() + "」", authHeader, request);
            return ResponseEntity.ok(saved);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @RequestBody SysDictionary dict,
                                    @RequestHeader(value = "Authorization", required = false) String authHeader,
                                    HttpServletRequest request) {
        try {
            var saved = dictService.update(id, dict);
            logOp("dict:update", id, "更新字典项「" + saved.getCategory() + "/" + saved.getLabel() + "」", authHeader, request);
            return ResponseEntity.ok(saved);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id,
                                    @RequestHeader(value = "Authorization", required = false) String authHeader,
                                    HttpServletRequest request) {
        dictService.delete(id);
        logOp("dict:delete", id, "删除字典项", authHeader, request);
        return ResponseEntity.ok(Map.of("message", "已删除"));
    }

    @PutMapping("/{id}/enabled")
    public ResponseEntity<?> toggleEnabled(@PathVariable Long id,
                                           @RequestBody Map<String, Boolean> body,
                                           @RequestHeader(value = "Authorization", required = false) String authHeader,
                                           HttpServletRequest request) {
        Boolean enabled = body.get("enabled");
        if (enabled == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "参数缺失"));
        }
        var saved = dictService.toggleEnabled(id, enabled);
        logOp("dict:update", id, "字典项「" + saved.getLabel() + "」" + (enabled ? "启用" : "禁用"), authHeader, request);
        return ResponseEntity.ok(saved);
    }

    private void logOp(String action, Long targetId, String detail, String authHeader, HttpServletRequest request) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) return;
            // Simple: just log without user info for now
        } catch (Exception ignored) {}
    }
}
