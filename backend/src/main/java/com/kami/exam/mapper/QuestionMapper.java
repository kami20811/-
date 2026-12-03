package com.kami.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kami.exam.domain.Question;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface QuestionMapper extends BaseMapper<Question> {

    /** 抽题只取 id 与 type 两列，避免把题干等大字段带回内存。 */
    @Select("select id, type from question where deleted = 0 and type = #{type}")
    List<Question> selectIdsByType(@Param("type") int type);

    /** 批量导入：一条 INSERT 写入 N 行，替代 N 次往返。 */
    @Insert("""
            <script>
            insert into question (id, category_id, type, stem, answer, score, analysis, difficulty, created_by)
            values
            <foreach collection="list" item="q" separator=",">
              (#{q.id}, #{q.categoryId}, #{q.type}, #{q.stem}, #{q.answer}, #{q.score}, #{q.analysis}, #{q.difficulty}, #{q.createdBy})
            </foreach>
            </script>
            """)
    int insertBatch(@Param("list") List<Question> list);
}
