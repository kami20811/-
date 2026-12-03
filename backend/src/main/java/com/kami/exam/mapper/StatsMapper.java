package com.kami.exam.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface StatsMapper {

    /** 场次聚合：人数、均分、及格率，一条 SQL 出三列。 */
    @Select("""
            select count(*)                                             as students,
                   ifnull(round(avg(sr.total_score), 1), 0)             as avgScore,
                   ifnull(round(sum(case when sr.total_score >= 60 then 1 else 0 end) * 100.0 / count(*), 1), 0) as passRate
            from score_record sr
            join exam_student es on es.id = sr.exam_student_id
            where es.exam_id = #{examId} and sr.deleted = 0 and es.deleted = 0
            """)
    Map<String, Object> examSummary(@Param("examId") long examId);

    /** 分数段分布：CASE WHEN 分桶，仍是一条 SQL，不随记录数增长。 */
    @Select("""
            select case when sr.total_score < 60 then '0-59'
                        when sr.total_score < 70 then '60-69'
                        when sr.total_score < 80 then '70-79'
                        when sr.total_score < 90 then '80-89'
                        else '90-100' end as bucket,
                   count(*) as cnt
            from score_record sr
            join exam_student es on es.id = sr.exam_student_id
            where es.exam_id = #{examId} and sr.deleted = 0 and es.deleted = 0
            group by bucket
            order by field(bucket, '0-59', '60-69', '70-79', '80-89', '90-100')
            """)
    List<Map<String, Object>> distribution(@Param("examId") long examId);
}
