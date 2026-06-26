package com.exameditor;

import com.exameditor.model.SysDictionary;
import com.exameditor.repository.SysDictionaryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(3)
public class DictionarySeeder implements CommandLineRunner {

    private final SysDictionaryRepository repository;

    public DictionarySeeder(SysDictionaryRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        var defaults = List.of(
            // 性别
            dict("gender", "male", "男", 0),
            dict("gender", "female", "女", 1),
            dict("gender", "other", "其他", 2),

            // 学历
            dict("education", "high_school", "高中", 0),
            dict("education", "college", "大专", 1),
            dict("education", "bachelor", "本科", 2),
            dict("education", "master", "硕士", 3),
            dict("education", "phd", "博士", 4),

            // 年龄段
            dict("age_range", "under_18", "18岁以下", 0),
            dict("age_range", "18_25", "18-25", 1),
            dict("age_range", "26_35", "26-35", 2),
            dict("age_range", "36_45", "36-45", 3),
            dict("age_range", "over_46", "46岁以上", 4),

            // 婚姻状况
            dict("marriage", "single", "未婚", 0),
            dict("marriage", "married", "已婚", 1),
            dict("marriage", "divorced", "离异", 2),
            dict("marriage", "widowed", "丧偶", 3),

            // 城市级别
            dict("city_level", "tier_1", "一线城市", 0),
            dict("city_level", "tier_2", "二线城市", 1),
            dict("city_level", "tier_3", "三线城市", 2),
            dict("city_level", "tier_4", "四线及以下", 3),

            // 行业
            dict("industry", "tech", "IT/互联网", 0),
            dict("industry", "finance", "金融", 1),
            dict("industry", "education", "教育", 2),
            dict("industry", "medical", "医疗", 3),
            dict("industry", "manufacture", "制造", 4),
            dict("industry", "retail", "零售", 5),
            dict("industry", "other", "其他", 6),

            // 职业
            dict("occupation", "engineer", "工程师", 0),
            dict("occupation", "teacher", "教师", 1),
            dict("occupation", "doctor", "医生", 2),
            dict("occupation", "manager", "管理者", 3),
            dict("occupation", "student", "学生", 4),
            dict("occupation", "freelancer", "自由职业", 5),
            dict("occupation", "other", "其他", 6),

            // 国籍
            dict("nationality", "han", "汉族", 0),
            dict("nationality", "zhuang", "壮族", 1),
            dict("nationality", "hui", "回族", 2),
            dict("nationality", "manchu", "满族", 3),
            dict("nationality", "miao", "苗族", 4),
            dict("nationality", "uyghur", "维吾尔族", 5),
            dict("nationality", "other", "其他", 6),
            
            // 民族
            dict("ethnicity", "han", "汉族", 0),
            dict("ethnicity", "zhuang", "壮族", 1),
            dict("ethnicity", "hui", "回族", 2),
            dict("ethnicity", "manchu", "满族", 3),
            dict("ethnicity", "miao", "苗族", 4),
            dict("ethnicity", "uyghur", "维吾尔族", 5),
            dict("ethnicity", "other", "其他", 6)
        );

        repository.saveAll(defaults);
    }

    private SysDictionary dict(String category, String code, String label, int sortOrder) {
        var d = new SysDictionary();
        d.setCategory(category);
        d.setCode(code);
        d.setLabel(label);
        d.setSortOrder(sortOrder);
        d.setEnabled(true);
        return d;
    }
}
