package com.kami.exam.controller;

import com.kami.exam.common.Result;
import com.kami.exam.mapper.StatsMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/stats")
public class StatsController {

    private final StatsMapper stats;

    public StatsController(StatsMapper stats) {
        this.stats = stats;
    }

    /** 两条 SQL：一条聚合三列，一条分数段分桶；都不随成绩行数增长。 */
    @GetMapping("/exams/{examId}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Map<String, Object>> examStats(@PathVariable long examId) {
        Map<String, Object> summary = stats.examSummary(examId);
        List<Map<String, Object>> dist = stats.distribution(examId);
        return Result.ok(Map.of("summary", summary, "distribution", dist, "sqlCount", 2));
    }
}
