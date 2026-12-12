package com.kami.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kami.exam.common.BizException;
import com.kami.exam.common.PageResult;
import com.kami.exam.domain.Question;
import com.kami.exam.domain.QuestionOption;
import com.kami.exam.mapper.QuestionMapper;
import com.kami.exam.mapper.QuestionOptionMapper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class QuestionService {

    private final QuestionMapper questions;
    private final QuestionOptionMapper options;

    public QuestionService(QuestionMapper questions, QuestionOptionMapper options) {
        this.questions = questions;
        this.options = options;
    }

    public record OptionReq(String label, String content, boolean correct) {
    }

    public record CreateReq(Long categoryId, Integer type, String stem, String answer,
                            BigDecimal score, String analysis, Integer difficulty, List<OptionReq> options) {
    }

    public record OptionView(String label, String content, boolean correct) {
    }

    public record QuestionView(String id, Long categoryId, Integer type, String stem, String answer,
                               BigDecimal score, Integer difficulty, List<OptionView> options) {
    }

    public record ImportResult(int inserted, int skipped, int failed, long elapsedMs, String sampleError) {
    }

    public PageResult<QuestionView> page(long page, long size, Long categoryId, Integer type,
                                         String keyword, boolean withOptions, boolean slowMode) {
        Page<Question> p = new Page<>(page, size);
        LambdaQueryWrapper<Question> qw = new LambdaQueryWrapper<Question>()
                .eq(categoryId != null, Question::getCategoryId, categoryId)
                .eq(type != null, Question::getType, type)
                .like(keyword != null && !keyword.isBlank(), Question::getStem, keyword)
                .orderByDesc(Question::getId);
        Page<Question> result = questions.selectPage(p, qw);

        Map<Long, List<OptionView>> grouped = new HashMap<>();
        if (withOptions && !result.getRecords().isEmpty()) {
            List<Long> ids = result.getRecords().stream().map(Question::getId).toList();
            if (slowMode) {
                // 优化前：逐题查选项，SQL 条数 = 1 + N
                for (Long id : ids) {
                    List<QuestionOption> one = options.selectList(
                            new LambdaQueryWrapper<QuestionOption>().eq(QuestionOption::getQuestionId, id));
                    grouped.put(id, one.stream().map(o -> new OptionView(o.getLabel(), o.getContent(),
                            Integer.valueOf(1).equals(o.getIsCorrect()))).toList());
                }
            } else {
                // 优化后：一次 IN 查询，SQL 条数 = 2（count + list 之外仅 1 条）
                for (QuestionOption o : options.selectByQuestionIds(ids)) {
                    grouped.computeIfAbsent(o.getQuestionId(), k -> new ArrayList<>())
                            .add(new OptionView(o.getLabel(), o.getContent(), Integer.valueOf(1).equals(o.getIsCorrect())));
                }
            }
        }

        List<QuestionView> views = result.getRecords().stream()
                .map(q -> new QuestionView(String.valueOf(q.getId()), q.getCategoryId(), q.getType(), q.getStem(), q.getAnswer(),
                        q.getScore(), q.getDifficulty(), grouped.getOrDefault(q.getId(), List.of())))
                .toList();
        return new PageResult<>(result.getTotal(), page, size, views);
    }

    @Transactional
    public Long create(CreateReq req, long operatorId) {
        if (req.stem() == null || req.stem().isBlank()) {
            throw new BizException("题干不能为空");
        }
        boolean dup = questions.exists(new LambdaQueryWrapper<Question>()
                .eq(Question::getStem, req.stem())
                .eq(Question::getType, req.type())
                .eq(Question::getCategoryId, req.categoryId()));
        if (dup) {
            throw new BizException(409, "题干重复：同分类同题型下已存在相同题干");
        }
        Question q = new Question();
        q.setId(IdWorker.getId());
        q.setCategoryId(req.categoryId());
        q.setType(req.type());
        q.setStem(req.stem());
        q.setAnswer(req.answer());
        q.setScore(req.score() == null ? BigDecimal.ZERO : req.score());
        q.setAnalysis(req.analysis());
        q.setDifficulty(req.difficulty() == null ? 2 : req.difficulty());
        q.setCreatedBy(operatorId);
        questions.insert(q);

        if (req.options() != null) {
            int sort = 0;
            for (OptionReq o : req.options()) {
                QuestionOption op = new QuestionOption();
                op.setId(IdWorker.getId());
                op.setQuestionId(q.getId());
                op.setLabel(o.label());
                op.setContent(o.content());
                op.setIsCorrect(o.correct() ? 1 : 0);
                op.setSort(sort++);
                options.insert(op);
            }
        }
        return q.getId();
    }

    @Transactional
    public ImportResult importExcel(MultipartFile file, int batchSize, boolean slowMode) {
        long start = System.currentTimeMillis();
        int inserted = 0, skippedInFile = 0, skippedInDb = 0, failed = 0;
        String sampleError = "";
        List<Question> candidates = new ArrayList<>();
        Set<String> seenInFile = new HashSet<>();

        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                try {
                    Integer type = (int) row.getCell(0).getNumericCellValue();
                    String stem = row.getCell(1).getStringCellValue();
                    String answer = row.getCell(2).getStringCellValue();
                    BigDecimal score = BigDecimal.valueOf(row.getCell(3).getNumericCellValue());
                    long categoryId = (long) row.getCell(4).getNumericCellValue();

                    String key = categoryId + "|" + type + "|" + stem.trim();
                    if (!seenInFile.add(key)) {
                        skippedInFile++;
                        continue;
                    }

                    Question q = new Question();
                    q.setId(IdWorker.getId());
                    q.setCategoryId(categoryId);
                    q.setType(type);
                    q.setStem(stem);
                    q.setAnswer(answer);
                    q.setScore(score);
                    q.setDifficulty(2);
                    q.setCreatedBy(1L);
                    candidates.add(q);
                } catch (Exception rowEx) {
                    failed++;
                    if (sampleError.isEmpty()) {
                        sampleError = "第 " + (i + 1) + " 行：" + rowEx.getMessage();
                    }
                }
            }

            int step = Math.max(batchSize, 1);
            for (int from = 0; from < candidates.size(); from += step) {
                List<Question> batch = candidates.subList(from, Math.min(from + step, candidates.size()));
                if (slowMode) {
                    // 优化前：逐行查重 + 逐行插入，SQL 条数 ≈ 2N
                    for (Question q : batch) {
                        boolean dup = questions.exists(new LambdaQueryWrapper<Question>()
                                .eq(Question::getStem, q.getStem())
                                .eq(Question::getType, q.getType())
                                .eq(Question::getCategoryId, q.getCategoryId()));
                        if (dup) {
                            skippedInDb++;
                            continue;
                        }
                        questions.insert(q);
                        inserted++;
                    }
                } else {
                    // 优化后：整批一次 IN 查重 + 一次多值 INSERT，SQL 条数 = 2 每批
                    List<String> stems = batch.stream().map(Question::getStem).toList();
                    Set<String> existing = new HashSet<>(questions.selectObjs(
                            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Question>()
                                    .select("stem").in("stem", stems)));
                    List<Question> fresh = new ArrayList<>(batch.size());
                    for (Question q : batch) {
                        if (existing.contains(q.getStem())) {
                            skippedInDb++;
                        } else {
                            fresh.add(q);
                        }
                    }
                    if (!fresh.isEmpty()) {
                        questions.insertBatch(fresh);
                        inserted += fresh.size();
                    }
                }
            }
        } catch (org.apache.poi.openxml4j.exceptions.NotOfficeXmlFileException
                 | org.apache.poi.EmptyFileException e) {
            throw new BizException("文件不是有效的 Excel（.xlsx/.xls）");
        } catch (Exception e) {
            throw new BizException("导入失败：" + e.getMessage());
        }
        return new ImportResult(inserted, skippedInFile + skippedInDb, failed,
                System.currentTimeMillis() - start, sampleError);
    }
}
