package com.niexin.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.niexin.exam.entity.WrongQuestion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 错题本数据访问接口。
 */
@Mapper
public interface WrongQuestionMapper extends BaseMapper<WrongQuestion> {
}
