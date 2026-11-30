package com.niexin.exam.mapper;

import com.niexin.exam.entity.Question;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 真正的一次多 VALUES 批量插入，对比逐条 insert */
@Mapper
public interface BatchInsertMapper {
    @Insert({"<script>",
            "INSERT INTO question (category_id, content, type, answer, score, deleted) VALUES ",
            "<foreach collection='list' item='q' separator=',' >",
            "(#{q.categoryId}, #{q.content}, #{q.type}, #{q.answer}, #{q.score}, 0)",
            "</foreach>",
            "</script>"})
    int insertBatch(@Param("list") List<Question> list);
}
