package com.cxy.aihelp;

import com.cxy.aihelp.ai.aiHelper;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

@SpringBootTest
class AiHelpApplicationTests {

    @Resource
    private aiHelper aiHelper;

    @Test
    void contextLoads() {
    }

    @Test
    void chat(){
        aiHelper.chat("我是程序员小白,来自广西柳州市。项目经历：和睦安系统线上搭建平台，主要负责源码修改。工作内容：负责桌面运维、会议支持、代码维护等" +
                "。其他：喜欢打羽毛球、跑步；个人学习能力高。");
    }

    @Test
    void chatWithMessage() throws IOException {
        byte[] imageBytes = Files.readAllBytes(Path.of("C:/Users/cxy/Desktop/test.jpg"));
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        UserMessage userMessage = UserMessage.from(
                TextContent.from("描述图片"),
                ImageContent.from(base64Image, "image/jpg", ImageContent.DetailLevel.AUTO)
        );
        aiHelper.chat(userMessage);
    }


}
