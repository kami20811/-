package com.kami.exam.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kami.exam.common.BizException;
import com.kami.exam.common.PageResult;
import com.kami.exam.common.Result;
import com.kami.exam.domain.Question;
import com.kami.exam.domain.QuestionCategory;
import com.kami.exam.mapper.QuestionCategoryMapper;
import com.kami.exam.mapper.QuestionMapper;
import com.kami.exam.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class QuestionController {

    private final QuestionService service;
    private final QuestionMapper questions;
    private final QuestionCategoryMapper categories;

    public QuestionController(QuestionService service, QuestionMapper questions,
                              QuestionCategoryMapper categories) {
        this.service = service;
        this.questions = questions;
        this.categories = categories;
    }

    @GetMapping("/questions")
    public Result<PageResult<QuestionService.QuestionView>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "true") boolean withOptions,
            @RequestParam(defaultValue = "false") boolean slow) {
        if (page < 1) {
            throw new BizException("页码必须 ≥1");
        }
        if (size < 1 || size > 100) {
            throw new BizException("每页条数必须在 1—100 之间");
        }
        return Result.ok(service.page(page, size, categoryId, type, keyword, withOptions, slow));
    }

    @PostMapping("/questions")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Long> create(@Valid @RequestBody QuestionService.CreateReq req, Authentication auth) {
        long operatorId = (long) auth.getDetails();
        return Result.ok(service.create(req, operatorId));
    }

    @PutMapping("/questions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody QuestionService.CreateReq req) {
        Question q = questions.selectById(id);
        if (q == null) {
            throw new BizException(404, "题目不存在");
        }
        q.setStem(req.stem());
        q.setType(req.type());
        q.setAnswer(req.answer());
        q.setScore(req.score());
        q.setCategoryId(req.categoryId());
        questions.updateById(q);
        return Result.ok();
    }

    @PostMapping("/questions/import")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<QuestionService.ImportResult> importExcel(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "500") int batchSize,
            @RequestParam(defaultValue = "false") boolean slow) {
        return Result.ok(service.importExcel(file, batchSize, slow));
    }

    @GetMapping("/question-categories")
    public Result<List<QuestionCategory>> listCategories() {
        return Result.ok(categories.selectList(new LambdaQueryWrapper<QuestionCategory>()
                .orderByAsc(QuestionCategory::getSort)));
    }

    @PostMapping("/question-categories")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Long> createCategory(@RequestBody QuestionCategory category) {
        categories.insert(category);
        return Result.ok(category.getId());
    }
}
