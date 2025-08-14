package com.caih.aippt.controller;

import com.caih.aippt.properties.LlmProperties;
import com.caih.aippt.util.JsonUtil;
import com.caih.aippt.util.MapWrapper;
import com.caih.aippt.util.Maps;
import lombok.Data;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.util.Map;
import java.util.Stack;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Controller
@RequestMapping("/llm")
public class LlmController {
    @Autowired
    private LlmProperties properties;

    private WebClient webClient;

    public LlmController() {
        this.webClient = WebClient.builder().build();
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(String input) {
        StreamRequest request = new StreamRequest();
        request.setName("md2json");
        request.setInput(input);
        return stream(request);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestBody StreamRequest request) {
        SseEmitter emitter = new SseEmitter(Duration.ofMinutes(5).toMillis());
        new Thread(() -> {
            try {
                write(emitter, request);
                emitter.complete();
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        }).start();
        return emitter;
    }

    @SneakyThrows
    private void write(SseEmitter emitter, StreamRequest request) {
        String name = request.getName();
        LlmProperties.Api apiProperties = properties.get(name);
        if (apiProperties == null) {
            return;
        }

        Consumer<String> consumer = null;
        if ("md2json".equals(name)) {
            consumer = new JsonConsumer(emitter);
        } else {
            consumer = new TextConsumer(emitter);
        }

        CountDownLatch countDownLatch = new CountDownLatch(1);
        webClient.post()
                .uri(apiProperties.getUrl())
                .headers(headers -> {
                    headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
                    headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + apiProperties.getToken());
                })
                .bodyValue(Maps.of("inputs", Maps.of("query", request.getInput()),
                        "response_mode", "streaming",
                        "user", apiProperties.getUser()))
                .retrieve()
                .bodyToFlux(String.class)
                .doFinally(signalType -> countDownLatch.countDown())
                .subscribe(consumer);
        countDownLatch.await();
        TimeUnit.MILLISECONDS.sleep(500);
    }

    public static class JsonConsumer extends AbsConsumer {
        Stack<Character> stack;
        StringBuffer buffer;
        private SseEmitter emitter;

        public JsonConsumer(SseEmitter emitter) {
            this.emitter = emitter;
            this.stack = new Stack<>();
            this.buffer = new StringBuffer();
        }

        @Override
        protected void accept0(String data) throws Exception {
            char[] chars = data.toCharArray();
            for (char c : chars) {
                buffer.append(c);
                if (c == '{' || c == '[') {
                    stack.push(c);
                } else if (!stack.isEmpty()) {
                    if (c == '}') {
                        if (stack.peek() == '{') {
                            stack.pop();
                        }
                    } else if (c == ']') {
                        if (stack.peek() == '[') {
                            stack.pop();
                        }
                    }
                }

                if (stack.isEmpty()) {
                    data = buffer.toString();
                    System.out.println("【data】" + data);
                    SseEmitter.SseEventBuilder event = SseEmitter.event()
                            .name("message")
                            .data(data);
                    emitter.send(event);
                    buffer.setLength(0);
                }
            }
        }
    }

    public static class TextConsumer extends AbsConsumer {
        private SseEmitter emitter;

        public TextConsumer(SseEmitter emitter) {
            this.emitter = emitter;
        }

        @Override
        protected void accept0(String data) throws Exception {
            SseEmitter.SseEventBuilder event = SseEmitter.event()
                    .name("message")
                    .data(data);
            emitter.send(event);
        }
    }

    public static abstract class AbsConsumer implements Consumer<String> {
        @SneakyThrows
        @Override
        public void accept(String data) {
            MapWrapper dataMap = new MapWrapper(JsonUtil.deserialize(data, Map.class));
            String answer = StringUtils.trim(dataMap.getString("answer"));
            if (StringUtils.isNotEmpty(answer)) {
                System.out.println("【answer】" + answer);
                accept0(answer);
            }
        }

        protected abstract void accept0(String data) throws Exception;
    }

    @Data
    public static class StreamRequest {
        private String name;
        private String input;
    }
}
