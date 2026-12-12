package com.kami.exam.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface PaperMapper {

    @Insert("""
            insert into paper (id, title, total_score, status, created_by)
            values (#{id}, #{title}, #{totalScore}, #{status}, #{createdBy})
            """)
    int insertPaper(@Param("id") long id, @Param("title") String title,
                    @Param("totalScore") BigDecimal totalScore, @Param("status") int status,
                    @Param("createdBy") long createdBy);

    @Insert("""
            <script>
            insert into paper_question (id, paper_id, question_id, score, sort, stem_snapshot)
            values
            <foreach collection="rows" item="r" separator=",">
              (#{r.id}, #{r.paperId}, #{r.questionId}, #{r.score}, #{r.sort}, #{r.stem})
            </foreach>
            </script>
            """)
    int insertPaperQuestions(@Param("rows") List<Map<String, Object>> rows);

    @Select("""
            select cast(p.id as char) as id, p.title, p.total_score as totalScore, p.status, p.create_time as createTime,
                   (select count(*) from paper_question pq where pq.paper_id = p.id and pq.deleted = 0) as questionCount
            from paper p
            where p.deleted = 0
            order by p.create_time desc
            """)
    List<Map<String, Object>> listPapers();

    /** 组卷预览：带答案，仅教师可见。 */
    @Select("""
            select cast(q.id as char) as id, q.type, q.stem, q.answer, pq.score, pq.sort
            from paper_question pq
            join question q on q.id = pq.question_id
            where pq.paper_id = #{paperId} and pq.deleted = 0
            order by pq.sort
            """)
    List<Map<String, Object>> paperQuestionsWithAnswer(@Param("paperId") long paperId);

    /** 考生取卷：不带答案。 */
    @Select("""
            select cast(q.id as char) as id, q.type, q.stem, pq.score, pq.sort
            from paper_question pq
            join question q on q.id = pq.question_id
            where pq.paper_id = #{paperId} and pq.deleted = 0
            order by pq.sort
            """)
    List<Map<String, Object>> paperQuestionsForStudent(@Param("paperId") long paperId);

    @Select("select id, title, total_score as totalScore, status from paper where id = #{id} and deleted = 0")
    Map<String, Object> findPaper(@Param("id") long id);
}
