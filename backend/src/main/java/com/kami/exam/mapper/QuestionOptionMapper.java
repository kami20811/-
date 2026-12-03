package com.kami.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kami.exam.domain.QuestionOption;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

public interface QuestionOptionMapper extends BaseMapper<QuestionOption> {

    /** 一页题目一次性取回全部选项（IN 查询），把 1+N 条 SQL 压到 1 条。 */
    @Select("""
            <script>
            select id, question_id, label, content, is_correct, sort
            from question_option
            where deleted = 0 and question_id in
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            order by question_id, sort
            </script>
            """)
    List<QuestionOption> selectByQuestionIds(@Param("ids") Collection<Long> ids);
}
