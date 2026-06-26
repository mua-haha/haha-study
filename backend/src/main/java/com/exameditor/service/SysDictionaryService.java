package com.exameditor.service;

import com.exameditor.model.SysDictionary;
import com.exameditor.repository.SysDictionaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SysDictionaryService {

    private final SysDictionaryRepository repository;

    public SysDictionaryService(SysDictionaryRepository repository) {
        this.repository = repository;
    }

    public List<SysDictionary> listAll() {
        return repository.findAllByOrderByCategoryAscSortOrderAsc();
    }

    public List<SysDictionary> listByCategory(String category) {
        return repository.findByCategoryOrderBySortOrderAsc(category);
    }

    public Map<String, List<SysDictionary>> listGrouped() {
        var all = repository.findAllByOrderByCategoryAscSortOrderAsc();
        var grouped = new LinkedHashMap<String, List<SysDictionary>>();
        for (var item : all) {
            grouped.computeIfAbsent(item.getCategory(), k -> new java.util.ArrayList<>()).add(item);
        }
        return grouped;
    }

    public List<String> listCategories() {
        return repository.findDistinctCategories();
    }

    @Transactional
    public SysDictionary create(SysDictionary dict) {
        if (repository.existsByCategoryAndCode(dict.getCategory(), dict.getCode())) {
            throw new RuntimeException("同分类下编码已存在: " + dict.getCategory() + "/" + dict.getCode());
        }
        return repository.save(dict);
    }

    @Transactional
    public SysDictionary update(Long id, SysDictionary dict) {
        var existing = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("字典项不存在"));
        if (repository.existsByCategoryAndCodeAndIdNot(dict.getCategory(), dict.getCode(), id)) {
            throw new RuntimeException("同分类下编码已存在: " + dict.getCategory() + "/" + dict.getCode());
        }
        existing.setCategory(dict.getCategory());
        existing.setCode(dict.getCode());
        existing.setLabel(dict.getLabel());
        existing.setSortOrder(dict.getSortOrder());
        existing.setEnabled(dict.isEnabled());
        existing.setRemark(dict.getRemark());
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        repository.deleteById(id);
    }

    @Transactional
    public void deleteByCategory(String category) {
        repository.deleteByCategory(category);
    }

    @Transactional
    public SysDictionary toggleEnabled(Long id, boolean enabled) {
        var dict = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("字典项不存在"));
        dict.setEnabled(enabled);
        return repository.save(dict);
    }
}
