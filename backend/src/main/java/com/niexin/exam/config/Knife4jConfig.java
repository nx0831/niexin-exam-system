package com.niexin.exam.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Knife4j / OpenAPI 3 接口文档配置 */
@Configuration
public class Knife4jConfig {
    @Bean
    public OpenAPI examOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("AI 辅助在线考试系统 API")
                .description("第二周核心模块接口文档：题目/试卷/考试/判卷/统计/权限")
                .version("1.0"));
    }
}
