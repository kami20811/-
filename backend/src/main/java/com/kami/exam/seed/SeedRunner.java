package com.kami.exam.seed;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.kami.exam.domain.QuestionCategory;
import com.kami.exam.domain.SysUser;
import com.kami.exam.mapper.QuestionCategoryMapper;
import com.kami.exam.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 只在 seed profile 下运行：写入三角色、三账号、四个题型分类。
 * 题目数据不在这里造，留给 Excel 导入接口实测。
 */
@Component
@Profile("seed")
public class SeedRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);

    private final SysUserMapper users;
    private final QuestionCategoryMapper categories;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;

    public SeedRunner(SysUserMapper users, QuestionCategoryMapper categories,
                      PasswordEncoder encoder, JdbcTemplate jdbc) {
        this.users = users;
        this.categories = categories;
        this.encoder = encoder;
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        String[][] roles = {{"1", "ADMIN", "管理员"}, {"2", "TEACHER", "教师"}, {"3", "STUDENT", "考生"}};
        for (String[] r : roles) {
            Integer n = jdbc.queryForObject("select count(*) from sys_role where code = ?", Integer.class, r[1]);
            if (n == null || n == 0) {
                jdbc.update("insert into sys_role(id, code, name) values (?, ?, ?)",
                        Long.parseLong(r[0]), r[1], r[2]);
            }
        }

        seedUser("admin", "管理员", 1L, "ADMIN");
        seedUser("teacher", "张老师", 2L, "TEACHER");
        seedUser("student", "李同学", 3L, "STUDENT");

        String[][] cats = {{"1001", "单选题"}, {"1002", "多选题"}, {"1003", "判断题"}, {"1004", "填空题"}};
        for (String[] c : cats) {
            Integer n = jdbc.queryForObject("select count(*) from question_category where id = ?",
                    Integer.class, Long.parseLong(c[0]));
            if (n == null || n == 0) {
                QuestionCategory qc = new QuestionCategory();
                qc.setId(Long.parseLong(c[0]));
                qc.setParentId(0L);
                qc.setName(c[1]);
                qc.setSort(Integer.parseInt(c[0]) - 1001);
                categories.insert(qc);
            }
        }
        log.info("seed done: {} users, {} categories",
                users.selectCount(new LambdaQueryWrapper<>()),
                categories.selectCount(new LambdaQueryWrapper<>()));
    }

    private void seedUser(String username, String realName, long roleId, String roleCode) {
        SysUser existing = users.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        long userId;
        if (existing == null) {
            SysUser u = new SysUser();
            u.setId(IdWorker.getId());
            u.setUsername(username);
            u.setPassword(encoder.encode("123456"));
            u.setRealName(realName);
            u.setStatus(1);
            users.insert(u);
            userId = u.getId();
        } else {
            userId = existing.getId();
        }
        Integer n = jdbc.queryForObject(
                "select count(*) from sys_user_role where user_id = ? and role_id = ?",
                Integer.class, userId, roleId);
        if (n == null || n == 0) {
            jdbc.update("insert into sys_user_role(user_id, role_id) values (?, ?)", userId, roleId);
        }
        log.info("user {} (id={}) role={}", username, userId, roleCode);
    }

    @SuppressWarnings("unused")
    private List<String> unused() {
        return List.of();
    }
}
