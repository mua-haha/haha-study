package com.exameditor.repository;

import com.exameditor.model.SysDictionary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SysDictionaryRepository extends JpaRepository<SysDictionary, Long> {

    List<SysDictionary> findByCategoryAndEnabledTrueOrderBySortOrderAsc(String category);

    List<SysDictionary> findByCategoryOrderBySortOrderAsc(String category);

    List<SysDictionary> findAllByOrderByCategoryAscSortOrderAsc();

    boolean existsByCategoryAndCode(String category, String code);

    boolean existsByCategoryAndCodeAndIdNot(String category, String code, Long id);

    @Query("SELECT DISTINCT d.category FROM SysDictionary d ORDER BY d.category")
    List<String> findDistinctCategories();

    void deleteByCategory(String category);
}
