package com.kami.exam.controller;

import com.kami.exam.common.BizException;
import com.kami.exam.common.Result;
import com.kami.exam.service.PaperBuilderService;
import com.kami.exam.service.PaperService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/papers")
public class PaperController {

    private final PaperService papers;
    private final PaperBuilderService builder;

    public PaperController(PaperService papers, PaperBuilderService builder) {
        this.papers = papers;
        this.builder = builder;
    }

    /** 随机抽题：{"ratio": {"1": 8, "2": 4, "3": 8}} */
    public record DrawReq(Map<String, Integer> ratio) {
    }

    /** 手工组卷：{"title": "...", "questionIds": [123, 456]} */
    public record CreateReq(String title, List<Long> questionIds) {
    }

    @PostMapping("/draw")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<PaperService.DrawResult> draw(@RequestBody DrawReq req) {
        if (req.ratio() == null || req.ratio().isEmpty()) {
            throw new BizException("抽题比例不能为空");
        }
        Map<Integer, Integer> ratio = new LinkedHashMap<>();
        req.ratio().forEach((k, v) -> {
            int type;
            try {
                type = Integer.parseInt(k);
            } catch (NumberFormatException e) {
                throw new BizException("题型必须是 1—4 的数字：" + k);
            }
            if (type < 1 || type > 4) {
                throw new BizException("题型必须在 1—4 之间：" + k);
            }
            if (v == null || v < 0) {
                throw new BizException("题数不能为负数");
            }
            ratio.put(type, v);
        });
        return Result.ok(papers.draw(ratio));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Map<String, Object>> create(@RequestBody CreateReq req, Authentication auth) {
        long operatorId = (long) auth.getDetails();
        long paperId = builder.createFromSelection(req.title(), req.questionIds(), operatorId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("paperId", String.valueOf(paperId));
        data.put("questionCount", req.questionIds() == null ? 0 : req.questionIds().size());
        return Result.ok(data);
    }

    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(builder.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<PaperBuilderService.PaperView> detail(@PathVariable long id) {
        return Result.ok(builder.detail(id));
    }
}
