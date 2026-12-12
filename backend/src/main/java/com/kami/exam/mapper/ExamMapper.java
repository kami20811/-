package com.kami.exam.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface ExamMapper {

    @Insert("""
            insert into exam (id, paper_id, title, start_time, end_time, duration_min, status)
            values (#{id}, #{paperId}, #{title}, #{startTime}, #{endTime}, #{durationMin}, 1)
            """)
    int insertExam(@Param("id") long id, @Param("paperId") long paperId, @Param("title") String title,
                   @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime,
                   @Param("durationMin") int durationMin);

    @Select("select id, paper_id as paperId, title, duration_min as durationMin, start_time as startTime, end_time as endTime, status from exam where id = #{id} and deleted = 0")
    Map<String, Object> findExam(@Param("id") long id);

    @Select("""
            select cast(e.id as char) as id, e.paper_id as paperId, e.title, e.duration_min as durationMin,
                   p.total_score as totalScore
            from exam e join paper p on p.id = e.paper_id
            where e.deleted = 0 and e.status = 1 order by e.create_time desc
            """)
    List<Map<String, Object>> listExams();

    @Insert("""
            insert into exam_student (id, exam_id, user_id, start_at, deadline, status)
            values (#{id}, #{examId}, #{userId}, #{startAt}, #{deadline}, 1)
            """)
    int insertExamStudent(@Param("id") long id, @Param("examId") long examId, @Param("userId") long userId,
                          @Param("startAt") LocalDateTime startAt, @Param("deadline") LocalDateTime deadline);

    @Select("select id, exam_id as examId, user_id as userId, start_at as startAt, deadline, submit_at as submitAt, status from exam_student where id = #{id} and deleted = 0")
    Map<String, Object> findExamStudent(@Param("id") long id);

    @Select("select id, exam_id as examId, user_id as userId, status, submit_at as submitAt from exam_student where exam_id = #{examId} and user_id = #{userId} and deleted = 0")
    Map<String, Object> findStudentByExam(@Param("examId") long examId, @Param("userId") long userId);

    @Update("update exam_student set status = 2, submit_at = #{submitAt} where id = #{id}")
    int markSubmitted(@Param("id") long id, @Param("submitAt") LocalDateTime submitAt);

    @Insert("""
            <script>
            insert into answer_record (id, exam_student_id, question_id, answer, score, graded)
            values
            <foreach collection="rows" item="r" separator=",">
              (#{r.id}, #{r.examStudentId}, #{r.questionId}, #{r.answer}, #{r.score}, 1)
            </foreach>
            </script>
            """)
    int insertAnswers(@Param("rows") List<Map<String, Object>> rows);

    @Insert("""
            insert into score_record (id, exam_student_id, objective_score, subjective_score, total_score, passed, graded_at)
            values (#{id}, #{examStudentId}, #{objective}, 0, #{total}, #{passed}, #{gradedAt})
            """)
    int insertScore(@Param("id") long id, @Param("examStudentId") long examStudentId,
                    @Param("objective") BigDecimal objective, @Param("total") BigDecimal total,
                    @Param("passed") int passed, @Param("gradedAt") LocalDateTime gradedAt);

    @Select("select total_score as totalScore, objective_score as objectiveScore, passed from score_record where exam_student_id = #{examStudentId}")
    Map<String, Object> findScore(@Param("examStudentId") long examStudentId);
}
