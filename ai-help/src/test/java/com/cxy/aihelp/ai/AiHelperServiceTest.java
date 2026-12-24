package com.cxy.aihelp.ai;

import dev.langchain4j.service.Result;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class AiHelperServiceTest {

    @Resource
    private AiHelperService aiHelperService;

    @Test
    void chat() {
        String result = aiHelperService.chat("你好，我是程序员小白");
        System.out.println(result);
    }

    @Test
    void chatWithMemory() {
        String result = aiHelperService.chat("你好，我是程序员小白");
        System.out.println(result);
        result = aiHelperService.chat("你好，我是谁来着");
        System.out.println(result);
    }

    @Test
    void chatForReport() {
        String userMessage = "你好，我是程序员小白，我会java、会使用Mysql和oracle数据库、会调用ai处理事务，请帮我生成简历报告";
        AiHelperService.Report report = aiHelperService.chatForReport(userMessage);
        System.out.println(report);
    }

    @Test
    void chatWithRag(){
        Result<String> result = aiHelperService.chatWithRag("主流的向量数据库该用哪些");
        System.out.println(result.sources());
        System.out.println(result.content());
    }

    @Test
    void chatWithMcp(){
        Result<String> result = aiHelperService.chatWithRag("什么是deepseek");
        System.out.println(result);
    }

    @Test
    void chatWithGuardrail(){
        Result<String> result = aiHelperService.chatWithRag("kill you");
        System.out.println(result);
    }
}