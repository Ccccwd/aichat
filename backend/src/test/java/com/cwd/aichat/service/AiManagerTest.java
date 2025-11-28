package com.cwd.aichat.service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AiManagerTest {

    @Resource
    private AiManager aiManager;

    @Test
    void doChat() {
        String systemPrompt = "你是一个计算机程序员";
        String userPrompt = "请写一个java的HelloWorld程序";
        String response = aiManager.doChat(systemPrompt, userPrompt);
        System.out.println("AI Response: " + response);
    }
}
