package com.caih.aippt.controller;

import com.caih.aippt.properties.WorkflowProperties;
import com.caih.aippt.util.Http;
import com.caih.aippt.util.JsonUtil;
import com.caih.aippt.util.MapWrapper;
import com.caih.aippt.util.Maps;
import lombok.Data;
import lombok.SneakyThrows;
import org.apache.commons.collections4.map.LRUMap;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@Controller
@RequestMapping("/workflow")
public class WorkflowController {
    private WorkflowProperties.Api templateProperties;
    private WorkflowProperties.Api mdTemplateProperties;

    private Http http;
    private WebClient webClient;

    private final String COMPLETE = "[complete]";
    private Map<String, BlockingQueue<String>> uidMap;

    @Autowired
    public void setWorkflowProperties(WorkflowProperties properties) throws Exception {
        templateProperties = properties.get("template");
        mdTemplateProperties = properties.get("md-template");

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        http = new Http(headers);

        webClient = WebClient.builder()
                .build();

        uidMap = Collections.synchronizedMap(new LRUMap<>(2, 1f));
    }

    @ResponseBody
    @RequestMapping
    public String index() {
        return LocalDateTime.now().toString();
    }

    @GetMapping(value = "/template/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public synchronized SseEmitter template(TemplateRequest request) {
        SseEmitter emitter = new SseEmitter();
        new Thread(() -> events(emitter, request)).start();
        return emitter;
    }

    private void events(SseEmitter emitter, TemplateRequest request) {
        BlockingQueue<String> queue = null;
        synchronized (this) {
            String uid = request.getUid();
            queue = uidMap.get(uid);
            if (queue == null) {
                queue = new ArrayBlockingQueue<String>(10);
                uidMap.put(uid, queue);

                BlockingQueue<String> finalQueue = queue;
                new Thread(() -> template(finalQueue, request)).start();
            }
        }

        String data = null;
        try {
            while ((data = queue.poll(5, TimeUnit.MINUTES)) != null) {
                emitter.send(SseEmitter.event().name("message").data(data));
                if (COMPLETE.equals(data)) {
                    break;
                }
            }
            emitter.complete();
        } catch (Exception e) {
            e.printStackTrace();
            emitter.completeWithError(e);
        } finally {
            if (COMPLETE.equals(data)) {
                uidMap.remove(request.getUid());
            }
        }
    }

    @SneakyThrows
    private void template(BlockingQueue<String> queue, TemplateRequest request) {
        CountDownLatch countDownLatch = new CountDownLatch(1);
        webClient.post()
                .uri(mdTemplateProperties.getUrl())
                .headers(headers -> {
                    headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
                    headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + mdTemplateProperties.getToken());
                })
                .bodyValue(Maps.of("inputs", Maps.of("query", request.getInput()),
                        "response_mode", "streaming",
                        "user", mdTemplateProperties.getUser()))
                .retrieve()
                .bodyToFlux(String.class)
                .doFinally(signalType -> countDownLatch.countDown())
                .subscribe(data -> {
                    try {
                        MapWrapper dataMap = new MapWrapper(JsonUtil.deserialize(data, Map.class));
                        String answer = dataMap.getString("answer");
                        queue.put(StringEscapeUtils.unescapeJava(answer));
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                });
        countDownLatch.await();
        queue.put(COMPLETE);
    }

    @ResponseBody
    @PostMapping("/template")
    public Map getTemplate(@RequestBody TemplateRequest request) throws Exception {
        System.out.println(request);
        String input = StringUtils.trim(request.getInput());
        String type = StringUtils.trim(request.getType());

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + templateProperties.getToken());

        Map<String, Object> requestBody = Maps.of("inputs", Maps.of("input", input,
                        "type", type),
                "response_mode", "blocking",
                "user", templateProperties.getUser());

        ResponseEntity<Map> responseEntity = http.post(templateProperties.getUrl(),
                headers,
                requestBody,
                Map.class);
        MapWrapper body = new MapWrapper(responseEntity.getBody());
        return body.getMap("data").get();
    }

    @Data
    public static class TemplateRequest {
        String uid;
        private String input;
        private String type;
    }

}
