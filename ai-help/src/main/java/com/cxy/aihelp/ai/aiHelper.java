package com.cxy.aihelp.ai;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class aiHelper {

    @Resource
    private ChatModel myQwenChatModel;

    private static final String SYSTEM_MESSAGE = """
            你是一个简历编写的小助手，帮助用户精简和加工简历的布局，并进行合理的排版，重点以4个方向排列：
            1.精简的展示教育经历
            2.细致地展现出所作的项目成果
            3.汇总好做过的工作履历
            4.其他的爱好和个人性格
            请用简洁的语音回答，生成完整的简历。
            """;

    //简单对话
    public String chat(String message){
        SystemMessage systemMessage = SystemMessage.from(SYSTEM_MESSAGE);
        UserMessage userMessage = UserMessage.from(message);
        ChatResponse chatResponse = myQwenChatModel.chat(systemMessage, userMessage);
        AiMessage aiMessage = chatResponse.aiMessage();
        log.info("AI 输出:" + aiMessage.toString());
        return aiMessage.text();
    }

    //自定义用户信息
    public String chat(UserMessage userMessage){
        ChatResponse chatResponse = myQwenChatModel.chat(userMessage);
        AiMessage aiMessage = chatResponse.aiMessage();
        log.info("AI 输出:" + aiMessage.toString());
        return aiMessage.text();
    }
}
