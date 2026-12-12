package com.kami.exam.controller;

import com.kami.exam.common.BizException;
import com.kami.exam.common.Result;
import com.kami.exam.service.ExamService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ExamController {

    private final ExamService exams;

    public ExamController(ExamService exams) {
        this.exams = exams;
    }

    public record CreateExamReq(Long paperId, String title, Integer durationMin) {
    }

    public record SubmitReq(List<ExamService.AnswerItem> answers) {
    }

    @PostMapping("/exams")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Map<String, Object>> create(@RequestBody CreateExamReq req) {
        if (req.paperId() == null) {
            throw new BizException("请先选择试卷");
        }
        int duration = req.durationMin() == null ? 30 : req.durationMin();
        long id = exams.createExam(req.paperId(), req.title(), duration);
        return Result.ok(Map.of("examId", String.valueOf(id)));
    }

    @GetMapping("/exams")
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(exams.listExams());
    }

    /** 考生开考：返回试卷（不含答案）与截止时间。 */
    @PostMapping("/exams/{id}/start")
    public Result<Map<String, Object>> start(@PathVariable long id, Authentication auth) {
        long userId = (long) auth.getDetails();
        return Result.ok(exams.start(id, userId));
    }

    /** 交卷：服务端判分并落库。 */
    @PostMapping("/exam-students/{id}/submit")
    public Result<Map<String, Object>> submit(@PathVariable long id, @RequestBody SubmitReq req,
                                              Authentication auth) {
        long userId = (long) auth.getDetails();
        return Result.ok(exams.submit(id, req.answers(), userId));
    }

    @GetMapping("/exam-students/{id}/score")
    public Result<Map<String, Object>> score(@PathVariable long id, Authentication auth) {
        long userId = (long) auth.getDetails();
        return Result.ok(exams.myScore(id, userId));
    }
}
