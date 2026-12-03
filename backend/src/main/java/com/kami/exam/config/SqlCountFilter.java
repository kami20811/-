package com.kami.exam.config;

import com.kami.exam.common.SqlCounter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 请求开始时清零计数，结束时写一条 [sql] 日志。
 * 响应体已被提交时无法再改响应头，所以以日志为准（便于脚本解析，也不影响业务返回）。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SqlCountFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("SQL-COUNT");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        SqlCounter.reset();
        try {
            chain.doFilter(request, response);
        } finally {
            int count = SqlCounter.get();
            log.info("[sql] {} {} sql={}", request.getMethod(), request.getRequestURI(), count);
            if (!response.isCommitted()) {
                response.setHeader("X-Sql-Count", String.valueOf(count));
            }
        }
    }
}
