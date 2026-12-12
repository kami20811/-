package com.kami.exam.controller;

import com.kami.exam.common.Result;
import com.kami.exam.service.GradingService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** 判分预览：给演示页和联调用，不落库。 */
@RestController
@RequestMapping("/api/v1/grade")
public class GradingController {

    public record PreviewReq(int type, String correct, String student, BigDecimal fullScore) {
    }

    @PostMapping("/preview")
    public Result<Map<String, Object>> preview(@RequestBody PreviewReq req) {
        if (req.type() < 1 || req.type() > 4) {
            throw new com.kami.exam.common.BizException("题型必须是 1-4");
        }
        BigDecimal score = GradingService.grade(req.type(), req.correct(), req.student(), req.fullScore());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("type", req.type());
        data.put("correct", req.correct());
        data.put("student", req.student());
        data.put("fullScore", req.fullScore());
        data.put("score", score);
        return Result.ok(data);
    }
}
