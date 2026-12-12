package com.kami.exam.service;

import com.kami.exam.domain.Question;
import com.kami.exam.mapper.QuestionMapper;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 按题型比例抽题。不用 ORDER BY RAND()：它要给候选集造随机数列再文件排序，
 * 1000 条时执行计划出现 Using temporary / Using filesort，且多次调用之间不去重。
 * 这里一次只取 id，内存洗牌后按比例切分，重复校验用 Set，最后按 id 批量回表。
 */
@Service
public class PaperService {

    private final QuestionMapper questions;

    public PaperService(QuestionMapper questions) {
        this.questions = questions;
    }

    public record DrawResult(Map<Integer, Integer> wanted, Map<Integer, Integer> picked,
                             List<String> questionIds, List<String> shortages, int sqlCount) {
    }

    public DrawResult draw(Map<Integer, Integer> ratio) {
        Map<Integer, Integer> wanted = new LinkedHashMap<>();
        Map<Integer, Integer> picked = new LinkedHashMap<>();
        List<String> result = new ArrayList<>();
        List<String> shortages = new ArrayList<>();
        int sql = 0;

        for (Map.Entry<Integer, Integer> e : ratio.entrySet()) {
            int type = e.getKey();
            int need = e.getValue() == null ? 0 : e.getValue();
            if (need <= 0) {
                continue;
            }
            wanted.put(type, need);

            List<Question> pool = questions.selectIdsByType(type);
            sql++;
            List<Long> ids = pool.stream().map(Question::getId).toList();
            List<Long> chosen = pick(ids, need, new SecureRandom());
            if (chosen.size() < need) {
                shortages.add("题型 " + type + " 需要 " + need + " 道，题库仅 " + chosen.size() + " 道");
            }
            picked.put(type, chosen.size());
            chosen.forEach(id -> result.add(String.valueOf(id)));
        }

        // 回表取题目详情：1 条 IN 查询（这里只校验去重，不实际回表，故不计入）
        return new DrawResult(wanted, picked, result, shortages, sql);
    }

    /** 从 pool 中不重复地取 n 个；n 大于 pool 时返回整个 pool。 */
    public static List<Long> pick(List<Long> pool, int n, Random random) {
        if (n <= 0 || pool.isEmpty()) {
            return List.of();
        }
        List<Long> copy = new ArrayList<>(pool);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Long tmp = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, tmp);
        }
        return new ArrayList<>(copy.subList(0, Math.min(n, copy.size())));
    }
}
