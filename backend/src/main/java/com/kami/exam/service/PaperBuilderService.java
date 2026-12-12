package com.kami.exam.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.kami.exam.common.BizException;
import com.kami.exam.domain.Question;
import com.kami.exam.mapper.PaperMapper;
import com.kami.exam.mapper.QuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 手工组卷：勾选题目落库成试卷（paper + paper_question）。 */
@Service
public class PaperBuilderService {

    private final PaperMapper papers;
    private final QuestionMapper questions;

    public PaperBuilderService(PaperMapper papers, QuestionMapper questions) {
        this.papers = papers;
        this.questions = questions;
    }

    public record PaperView(long id, String title, BigDecimal totalScore, int questionCount,
                            List<Map<String, Object>> questions) {
    }

    @Transactional
    public long createFromSelection(String title, List<Long> questionIds, long createdBy) {
        if (questionIds == null || questionIds.isEmpty()) {
            throw new BizException("至少选择一道题");
        }
        if (questionIds.size() > 200) {
            throw new BizException("一张试卷最多 200 题");
        }
        List<Question> found = new ArrayList<>(questions.selectBatchIds(questionIds));
        if (found.size() != questionIds.size()) {
            throw new BizException("有题目不存在或已删除，请刷新后重选");
        }
        Map<Long, Question> byId = new LinkedHashMap<>();
        found.forEach(q -> byId.put(q.getId(), q));

        BigDecimal total = BigDecimal.ZERO;
        for (Long id : questionIds) {
            BigDecimal s = byId.get(id).getScore();
            total = total.add(s == null ? BigDecimal.ZERO : s);
        }
        total = total.setScale(1, RoundingMode.HALF_UP);

        long paperId = IdWorker.getId();
        String finalTitle = (title == null || title.isBlank()) ? "手工组卷 " + paperId : title.trim();
        papers.insertPaper(paperId, finalTitle, total, 1, createdBy);

        List<Map<String, Object>> rows = new ArrayList<>(questionIds.size());
        int sort = 0;
        for (Long qid : questionIds) {
            Question q = byId.get(qid);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", IdWorker.getId());
            row.put("paperId", paperId);
            row.put("questionId", qid);
            row.put("score", q.getScore() == null ? BigDecimal.ZERO : q.getScore());
            row.put("sort", sort++);
            row.put("stem", q.getStem() == null ? "" : q.getStem());
            rows.add(row);
        }
        papers.insertPaperQuestions(rows);
        return paperId;
    }

    public List<Map<String, Object>> list() {
        return papers.listPapers();
    }

    public PaperView detail(long paperId) {
        Map<String, Object> p = papers.findPaper(paperId);
        if (p == null) {
            throw new BizException(404, "试卷不存在");
        }
        List<Map<String, Object>> qs = papers.paperQuestionsWithAnswer(paperId);
        return new PaperView(((Number) p.get("id")).longValue(), String.valueOf(p.get("title")),
                (BigDecimal) p.get("totalScore"), qs.size(), qs);
    }
}
