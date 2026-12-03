package com.kami.exam.service;

import com.kami.exam.domain.Question;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 客观题判分。分数一律 BigDecimal（标度 1），不用 double：
 * 0.5 分累加到 40 题时 double 会得到 19.999999，用 == 比较必然判错。
 */
public final class GradingService {

    private GradingService() {
    }

    public static BigDecimal grade(int type, String correct, String student, BigDecimal fullScore) {
        BigDecimal full = fullScore == null ? BigDecimal.ZERO : fullScore;
        switch (type) {
            case Question.TYPE_SINGLE:
            case Question.TYPE_JUDGE:
                return normalize(correct).equals(normalize(student)) && !normalize(student).isEmpty()
                        ? full : zero();
            case Question.TYPE_MULTI:
                return gradeMulti(correct, student, full);
            case Question.TYPE_BLANK:
                return normalizeBlank(correct).equals(normalizeBlank(student)) && !normalizeBlank(student).isEmpty()
                        ? full : zero();
            default:
                return zero();
        }
    }

    /** 多选：全对满分；只选了标准答案的子集（漏选）给一半；含任何错误选项记 0；空答案 0。 */
    static BigDecimal gradeMulti(String correct, String student, BigDecimal full) {
        Set<String> right = split(correct);
        Set<String> chosen = split(student);
        if (chosen.isEmpty()) {
            return zero();
        }
        if (!right.containsAll(chosen)) {
            return zero();
        }
        if (chosen.containsAll(right)) {
            return full.setScale(1, RoundingMode.HALF_UP);
        }
        return full.divide(BigDecimal.valueOf(2), 1, RoundingMode.HALF_UP);
    }

    static Set<String> split(String answer) {
        if (answer == null) {
            return new LinkedHashSet<>();
        }
        return Arrays.stream(normalize(answer).split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 去首尾空白、全角空格与内部空白，统一大写。 */
    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\u3000", " ").replaceAll("\\s+", " ").trim().toUpperCase();
    }

    /** 填空题比对更宽松：去掉全部空白（含全角），不做大小写区分之外的变换。 */
    static String normalizeBlank(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\u3000", "").replaceAll("\\s+", "").toUpperCase();
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
    }
}
