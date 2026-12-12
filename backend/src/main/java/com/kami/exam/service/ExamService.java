package com.kami.exam.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.kami.exam.common.BizException;
import com.kami.exam.mapper.ExamMapper;
import com.kami.exam.mapper.PaperMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 考试与作答：开考、取卷（去答案）、交卷判分落库。 */
@Service
public class ExamService {

    private final ExamMapper exams;
    private final PaperMapper papers;

    public ExamService(ExamMapper exams, PaperMapper papers) {
        this.exams = exams;
        this.papers = papers;
    }

    public record AnswerItem(String questionId, String answer) {
    }

    @Transactional
    public long createExam(long paperId, String title, int durationMin) {
        Map<String, Object> p = papers.findPaper(paperId);
        if (p == null) {
            throw new BizException(404, "试卷不存在，请先组卷");
        }
        if (durationMin < 1 || durationMin > 300) {
            throw new BizException("考试时长必须在 1—300 分钟之间");
        }
        long id = IdWorker.getId();
        LocalDateTime now = LocalDateTime.now();
        String t = (title == null || title.isBlank()) ? String.valueOf(p.get("title")) : title.trim();
        exams.insertExam(id, paperId, t, now, now.plusDays(7), durationMin);
        return id;
    }

    public List<Map<String, Object>> listExams() {
        return exams.listExams();
    }

    /** 开考：同一场次同一考生只能有一条记录，重复调用返回同一条（断点续答）。 */
    @Transactional
    public Map<String, Object> start(long examId, long userId) {
        Map<String, Object> exam = exams.findExam(examId);
        if (exam == null) {
            throw new BizException(404, "考试不存在");
        }
        long paperId = ((Number) exam.get("paperId")).longValue();
        int duration = ((Number) exam.get("durationMin")).intValue();

        Map<String, Object> existing = exams.findStudentByExam(examId, userId);
        long examStudentId;
        LocalDateTime deadline;
        if (existing != null) {
            int status = ((Number) existing.get("status")).intValue();
            if (status == 2) {
                throw new BizException(409, "这场考试已经交卷，不能重复开考");
            }
            examStudentId = ((Number) existing.get("id")).longValue();
            deadline = (LocalDateTime) existing.get("deadline");
        } else {
            examStudentId = IdWorker.getId();
            LocalDateTime startAt = LocalDateTime.now();
            deadline = startAt.plusMinutes(duration);
            try {
                exams.insertExamStudent(examStudentId, examId, userId, startAt, deadline);
            } catch (org.springframework.dao.DuplicateKeyException e) {
                throw new BizException(409, "同一考生不能重复开考");
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("examStudentId", String.valueOf(examStudentId));
        result.put("examId", String.valueOf(examId));
        result.put("title", exam.get("title"));
        result.put("durationMin", duration);
        result.put("deadline", deadline);
        result.put("questions", papers.paperQuestionsForStudent(paperId));
        return result;
    }

    /** 交卷：服务端判分，作答与成绩在同一事务内落库。 */
    @Transactional
    public Map<String, Object> submit(long examStudentId, List<AnswerItem> answers, long userId) {
        Map<String, Object> es = exams.findExamStudent(examStudentId);
        if (es == null) {
            throw new BizException(404, "开考记录不存在");
        }
        if (((Number) es.get("userId")).longValue() != userId) {
            throw new BizException(403, "不能提交他人的答卷");
        }
        if (((Number) es.get("status")).intValue() == 2) {
            throw new BizException(409, "这份答卷已经提交过了");
        }
        Map<String, Object> exam = exams.findExam(((Number) es.get("examId")).longValue());
        long paperId = ((Number) exam.get("paperId")).longValue();
        List<Map<String, Object>> qs = papers.paperQuestionsWithAnswer(paperId);

        Map<String, String> submitted = new LinkedHashMap<>();
        if (answers != null) {
            for (AnswerItem a : answers) {
                if (a.questionId() != null) {
                    submitted.put(a.questionId(), a.answer());
                }
            }
        }

        BigDecimal total = BigDecimal.ZERO.setScale(1);
        BigDecimal full = BigDecimal.ZERO.setScale(1);
        List<Map<String, Object>> detail = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> q : qs) {
            Object idObj = q.get("id");
            long qid = (idObj instanceof Number n) ? n.longValue() : Long.parseLong(String.valueOf(idObj));
            int type = ((Number) q.get("type")).intValue();
            BigDecimal score = (BigDecimal) q.get("score");
            String correct = String.valueOf(q.get("answer"));
            String given = submitted.getOrDefault(String.valueOf(qid), null);
            BigDecimal got = GradingService.grade(type, correct, given, score);
            total = total.add(got);
            full = full.add(score);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", IdWorker.getId());
            row.put("examStudentId", examStudentId);
            row.put("questionId", qid);
            row.put("answer", given == null ? "" : given);
            row.put("score", got);
            rows.add(row);

            Map<String, Object> d = new LinkedHashMap<>();
            d.put("questionId", String.valueOf(qid));
            d.put("type", type);
            d.put("stem", q.get("stem"));
            d.put("correct", correct);
            d.put("given", given == null ? "" : given);
            d.put("score", got);
            d.put("fullScore", score);
            detail.add(d);
        }
        if (!rows.isEmpty()) {
            exams.insertAnswers(rows);
        }
        BigDecimal fullScore = full;
        int passed = total.compareTo(fullScore.multiply(new BigDecimal("0.6"))) >= 0 ? 1 : 0;
        exams.insertScore(IdWorker.getId(), examStudentId, total, total, passed, LocalDateTime.now());
        exams.markSubmitted(examStudentId, LocalDateTime.now());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("examStudentId", String.valueOf(examStudentId));
        result.put("totalScore", total);
        result.put("fullScore", fullScore);
        result.put("passed", passed == 1);
        result.put("rightCount", detail.stream().filter(d -> ((BigDecimal) d.get("score")).compareTo(BigDecimal.ZERO) > 0).count());
        result.put("questionCount", detail.size());
        result.put("detail", detail);
        return result;
    }

    public Map<String, Object> myScore(long examStudentId, long userId) {
        Map<String, Object> es = exams.findExamStudent(examStudentId);
        if (es == null || ((Number) es.get("userId")).longValue() != userId) {
            throw new BizException(404, "没有这份答卷");
        }
        Map<String, Object> s = exams.findScore(examStudentId);
        if (s == null) {
            throw new BizException(404, "还没交卷");
        }
        return s;
    }

    /** 供控制器判断剩余时间。 */
    public long remainingSeconds(Map<String, Object> examStudent) {
        LocalDateTime deadline = (LocalDateTime) examStudent.get("deadline");
        return deadline == null ? 0 : Math.max(0, Duration.between(LocalDateTime.now(), deadline).getSeconds());
    }
}
