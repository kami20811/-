package com.kami.exam.service;

import com.kami.exam.domain.Question;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("客观题判分：题型 × 边界")
class GradingServiceTest {

    private static final BigDecimal TEN = new BigDecimal("10");

    private static BigDecimal grade(int type, String correct, String student) {
        return GradingService.grade(type, correct, student, TEN);
    }

    @Test
    @DisplayName("单选题答对给满分")
    void singleCorrect() {
        assertThat(grade(Question.TYPE_SINGLE, "A", "A")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("单选题答错给 0 分")
    void singleWrong() {
        assertThat(grade(Question.TYPE_SINGLE, "A", "C")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("单选题空答案给 0 分")
    void singleEmpty() {
        assertThat(grade(Question.TYPE_SINGLE, "A", "")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("单选题答案带空格仍判对")
    void singleWithSpace() {
        assertThat(grade(Question.TYPE_SINGLE, "A", "  A ")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("单选题小写字母按大写处理")
    void singleLowerCase() {
        assertThat(grade(Question.TYPE_SINGLE, "A", "a")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("判断题答对给满分")
    void judgeCorrect() {
        assertThat(grade(Question.TYPE_JUDGE, "T", "T")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("判断题答错给 0 分")
    void judgeWrong() {
        assertThat(grade(Question.TYPE_JUDGE, "T", "F")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("判断题空答案给 0 分")
    void judgeEmpty() {
        assertThat(grade(Question.TYPE_JUDGE, "T", "")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("多选题完全一致给满分")
    void multiSame() {
        assertThat(grade(Question.TYPE_MULTI, "A,C", "A,C")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("多选题顺序不同仍给满分")
    void multiDifferentOrder() {
        assertThat(grade(Question.TYPE_MULTI, "A,C", "C,A")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("多选题漏选给一半")
    void multiPartial() {
        assertThat(grade(Question.TYPE_MULTI, "A,C", "A")).isEqualByComparingTo("5.0");
    }

    @Test
    @DisplayName("多选题只答一个也按漏选给一半")
    void multiSingleChoice() {
        assertThat(grade(Question.TYPE_MULTI, "A,B,C", "B")).isEqualByComparingTo("5.0");
    }

    @Test
    @DisplayName("多选题含错误选项记 0 分")
    void multiWithWrongOption() {
        assertThat(grade(Question.TYPE_MULTI, "A,C", "A,B")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("多选题多选了不存在的选项记 0 分")
    void multiSuperset() {
        assertThat(grade(Question.TYPE_MULTI, "A,C", "A,C,D")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("多选题空答案记 0 分")
    void multiEmpty() {
        assertThat(grade(Question.TYPE_MULTI, "A,C", "")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("多选题答案含空格仍正确解析")
    void multiWithSpaces() {
        assertThat(grade(Question.TYPE_MULTI, "A, C", " A , C ")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("多选题重复项去重后按漏选处理")
    void multiDuplicate() {
        assertThat(grade(Question.TYPE_MULTI, "A,C", "A,A")).isEqualByComparingTo("5.0");
    }

    @Test
    @DisplayName("填空题完全一致给满分")
    void blankExact() {
        assertThat(grade(Question.TYPE_BLANK, "Spring Boot", "Spring Boot")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("填空题首尾空格忽略")
    void blankTrim() {
        assertThat(grade(Question.TYPE_BLANK, "Spring Boot", "  Spring Boot  ")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("填空题全角空格忽略")
    void blankFullWidthSpace() {
        assertThat(grade(Question.TYPE_BLANK, "Spring Boot", "Spring\u3000Boot")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("填空题大小写不敏感")
    void blankCaseInsensitive() {
        assertThat(grade(Question.TYPE_BLANK, "spring boot", "SPRING BOOT")).isEqualByComparingTo("10.0");
    }

    @Test
    @DisplayName("填空题空答案给 0 分")
    void blankEmpty() {
        assertThat(grade(Question.TYPE_BLANK, "Spring Boot", "")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("填空题答错给 0 分")
    void blankWrong() {
        assertThat(grade(Question.TYPE_BLANK, "Spring Boot", "Spring Cloud")).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("半分边界标度为 1，且 0.5 分累加 40 题不产生浮点误差")
    void halfScorePrecision() {
        BigDecimal half = GradingService.grade(Question.TYPE_MULTI, "A,C", "A", new BigDecimal("5"));
        assertThat(half).isEqualByComparingTo("2.5");
        assertThat(half.scale()).isEqualTo(1);

        BigDecimal sum = BigDecimal.ZERO.setScale(1);
        for (int i = 0; i < 40; i++) {
            sum = sum.add(GradingService.grade(Question.TYPE_MULTI, "A,C", "A", BigDecimal.ONE));
        }
        assertThat(sum).isEqualByComparingTo("20.0");
        assertThat(sum.scale()).isEqualTo(1);
    }
}
