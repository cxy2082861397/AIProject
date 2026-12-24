package com.cxy.aihelp.ai.guardrail;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;

import java.util.Set;

public class SafeInputGuardrail implements InputGuardrail {

    private static final Set<String> sensitiveWords = Set.of("kill","evil");

    @Override
    public InputGuardrailResult validate(UserMessage userMessage){
        //return InputGuardrail.super.validate(userMessage);
        String inputText = userMessage.singleText().toLowerCase();

        String[] words = inputText.split("\\W+");

        for(String word : words){
            if (sensitiveWords.contains(word)) {
                return failure("sensitive word detected：" + word);
            }
        }
        return success();
    }
}
