package com.kami.exam.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("抽题：不重复与容量边界")
class PaperServiceTest {

    private static List<Long> pool(int n) {
        List<Long> ids = new ArrayList<>(n);
        for (long i = 1; i <= n; i++) {
            ids.add(i);
        }
        return ids;
    }

    @Test
    @DisplayName("从 1000 条池子里抽 100 条，数量正确且无重复")
    void pickNoDuplicate() {
        List<Long> picked = PaperService.pick(pool(1000), 100, new Random(42));
        assertThat(picked).hasSize(100);
        assertThat(new HashSet<>(picked)).hasSize(100);
        assertThat(picked).allSatisfy(id -> assertThat(id).isBetween(1L, 1000L));
    }

    @Test
    @DisplayName("连抽 100 次，每次卷内都无重复")
    void pickHundredRounds() {
        Random random = new Random(7);
        for (int round = 0; round < 100; round++) {
            List<Long> picked = PaperService.pick(pool(1000), 20, random);
            assertThat(new HashSet<>(picked)).hasSize(20);
        }
    }

    @Test
    @DisplayName("要的比池子多时返回整个池子，不抛异常")
    void pickMoreThanPool() {
        List<Long> picked = PaperService.pick(pool(30), 50, new Random(1));
        assertThat(picked).hasSize(30);
    }

    @Test
    @DisplayName("要 0 道返回空集")
    void pickZero() {
        assertThat(PaperService.pick(pool(100), 0, new Random(1))).isEmpty();
    }

    @Test
    @DisplayName("空池子返回空集")
    void pickEmptyPool() {
        assertThat(PaperService.pick(List.of(), 10, new Random(1))).isEmpty();
    }

    @Test
    @DisplayName("原池子不被原地修改")
    void pickDoesNotMutatePool() {
        List<Long> source = pool(50);
        List<Long> copy = new ArrayList<>(source);
        PaperService.pick(source, 10, new Random(3));
        assertThat(source).isEqualTo(copy);
    }
}
