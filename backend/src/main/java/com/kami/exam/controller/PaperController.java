package com.kami.exam.controller;

import com.kami.exam.common.BizException;
import com.kami.exam.common.Result;
import com.kami.exam.service.PaperService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/papers")
public class PaperController {

    private final PaperService papers;

    public PaperController(PaperService papers) {
        this.papers = papers;
    }

    /** {"ratio": {"1": 8, "2": 4, "3": 8}} —— 题型 → 题数。 */
    public record DrawReq(Map<String, Integer> ratio) {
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
}
