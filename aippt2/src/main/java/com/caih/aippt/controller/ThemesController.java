package com.caih.aippt.controller;

import com.caih.aippt.dao.ThemesDao;
import com.caih.aippt.entity.ThemesEntity;
import com.caih.aippt.util.Http;
import com.caih.aippt.util.JsonUtil;
import com.caih.aippt.util.ListWrapper;
import com.caih.aippt.util.MapWrapper;
import lombok.Data;
import lombok.SneakyThrows;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.util.Assert;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import javax.script.Invocable;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.servlet.http.HttpSession;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Controller
public class ThemesController {
    @Autowired
    private ThemesDao themesDao;
    private Http http;

    public ThemesController() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_TYPE, MediaType.MULTIPART_FORM_DATA_VALUE);
        this.http = new Http(headers);
    }

    // 同步到低代码平台
    @PostMapping("/themes/syncToLowCodePlatform")
    public RedirectView syncToLowCodePlatform(HttpSession session, @RequestParam("file") MultipartFile file) {
        return new RedirectView("/themes/autoTag");
    }

    // 自动标注
    @GetMapping("/themes/autoTag")
    public ModelAndView autoTag(HttpSession session) throws Exception {
        ModelAndView modelAndView = new ModelAndView("themes/autoTag");

        pop(session, modelAndView, "title");
        pop(session, modelAndView, "script");
        pop(session, modelAndView, "output");
        pop(session, modelAndView, "log");
        pop(session, modelAndView, "error");
        return modelAndView;
    }

    @PostMapping("/themes/autoTag1")
    public RedirectView autoTag1(HttpSession session, @RequestParam("file") MultipartFile file, String script) {
        try {
            session.setAttribute("script", script);

            ScriptEngine engine = new ScriptEngineManager().getEngineByName("nashorn");
            engine.eval(script);
            Invocable invocable = (Invocable) engine;

            byte[] bytes = file.getBytes();
            String text = new String(bytes, StandardCharsets.UTF_8);
            MapWrapper map = new MapWrapper(JsonUtil.deserialize(text, Map.class));
            session.setAttribute("title", map.getString("title"));
            StringBuilder logBuilder = new StringBuilder();
            ListWrapper slides = map.getList("slides");

            int total = 0;
            for (int i = 0, size = slides.size(); i < size; i++) {
                MapWrapper slide = slides.get(i);
                String type = slide.getString("type");

                if (StringUtils.isEmpty(type)) {
                    type = "flex";
                    slide.get().put("type", type);
                }

                // 封面页
                if ("cover".equals(type)) {
                }
                // 目录页
                else if ("contents".equals(type)) {
                }
                // 过渡页
                else if ("transition".equals(type)) {
                }
                // 内容页
                else if ("content".equals(type)) {
                }
                // 内容页项目
                else if ("flex".equals(type)) {
                    Count count = flex(logBuilder, i + 1, slide, invocable);
                    if (!count.isZero()) {
                        logBuilder.append(count.itemTitle).append("（“列表项标题”）").append(" + ").append(count.item).append("（“列表项目”）")
                                .append(" = ").append(count.itemTitle + count.item).append("\n");
                        logBuilder.append("\n");
                        total += count.itemTitle + count.item;
                    }
                }
                // 结束页
                else if ("end".equals(type)) {
                }
            }
            logBuilder.append("\n");
            logBuilder.append("总数：").append(total).append("\n");
            logBuilder.append("\n");
            session.setAttribute("log", logBuilder.toString());
            session.setAttribute("output", JsonUtil.serialize(map.get()));
        } catch (Exception e) {
            session.setAttribute("error", e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
        }
        return new RedirectView("/themes/autoTag");
    }

    private Count flex(StringBuilder logBuilder, int page, MapWrapper slide, Invocable invocable) throws Exception {
        ListWrapper elements = slide.getList("elements");
        Count count = new Count();
        for (MapWrapper element : elements) {
            MapWrapper text = element.getMap("text");
            Type typ = setFlexTag(logBuilder, page,
                    () -> text.getString("content"),
                    content -> text.get().put("content", content),
                    type -> text.get().put("type", type),
                    invocable);
            if (typ == null) {
                typ = setFlexTag(logBuilder, page, () -> element.getString("content"),
                        content -> element.get().put("content", content),
                        type -> element.get().put("textType", type),
                        invocable);
            }

            if (typ != null) {
                switch (typ) {
                    case ITEM_TITLE:
                        count.itemTitle += 1;
                        break;
                    case ITEM:
                        count.item += 1;
                        break;
                }
            }
        }
        return count;
    }

    private Type setFlexTag(StringBuilder logBuilder,
                            int page,
                            Supplier<String> textSupplier,
                            Consumer<String> textConsumer,
                            Consumer<String> typeConsumer,
                            Invocable invocable) throws Exception {
        String text = StringUtils.trim(textSupplier.get());
        Document doc = null;
        try {
            doc = Jsoup.parse(text);
            text = StringUtils.trim(doc.text());
        } catch (Exception e) {
        }
        if (StringUtils.isEmpty(text)) {
            return null;
        }

        Object result = invocable.invokeFunction("getItemKey", text);
        String itemKey = Optional.ofNullable(result).map(Object::toString).map(StringUtils::trimToNull).orElse(null);
        if (itemKey != null) {
            typeConsumer.accept("item");
            logBuilder.append("第").append(page).append("页")
                    .append(" “").append(text).append("” ")
                    .append("设置类型为 “列表项目”");
            try {
                Object[] objects = setFontSize(doc, (tex, oldFontSize) -> {
                    try {
                        Object r = invocable.invokeFunction("getItemFontSize", tex, oldFontSize);
                        if (r != null) {
                            return r.toString();
                        }
                        return null;
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                if (objects != null) {
                    text = objects[0].toString();
                    textConsumer.accept(text);
                    logBuilder.append("，设置字体大小为 ").append(String.join("、", (List) objects[1]));
                }
            } catch (Exception e) {
            }
            logBuilder.append("，关键字：").append(itemKey);
            logBuilder.append("\n");
            return Type.ITEM;
        }

        result = invocable.invokeFunction("getItemTitleKey", text);
        String itemTitleKey = Optional.ofNullable(result).map(Object::toString).map(StringUtils::trimToNull).orElse(null);
        if (itemTitleKey != null) {
            typeConsumer.accept("itemTitle");
            logBuilder.append("第").append(page).append("页")
                    .append(" “").append(text).append("” ")
                    .append("设置类型为 “列表项标题”");
            try {
                Object[] objects = setFontSize(doc, (tex, oldFontSize) -> {
                    try {
                        Object r = invocable.invokeFunction("getItemTitleFontSize", tex, oldFontSize);
                        if (r != null) {
                            return r.toString();
                        }
                        return null;
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                if (objects != null) {
                    text = objects[0].toString();
                    textConsumer.accept(text);
                    logBuilder.append("，设置字体大小为 ").append(String.join("、", (List) objects[1]));
                }
            } catch (Exception e) {
            }
            logBuilder.append("，关键字：").append(itemTitleKey);
            logBuilder.append("\n");
            return Type.ITEM_TITLE;
        }

        return null;
    }

    private Object[] setFontSize(Document doc, BiFunction<String, String, String> fontSizeFunc) {
        if (doc == null) {
            return null;
        }

        // 选择所有元素
        Elements elements = doc.select("*");

        List<String> list = null;

        boolean isModified = false;
        for (Element element : elements) {
            String style = element.attr("style");
            if (style.contains("font-size")) {
                int index = -1;
                List<String> attrs = Arrays.stream(style.split(";")).map(String::trim).collect(Collectors.toList());
                for (int i = 0; i < attrs.size(); i++) {
                    String attr = attrs.get(i);
                    if (attr.startsWith("font-size:") && attr.endsWith("px")) {
                        index = i;
                        break;
                    }
                }
                if (index == -1) {
                    continue;
                }

                String attr = attrs.get(index);
                String oldFontSize = attr.substring("font-size:".length());
                String fontSize = StringUtils.trim(fontSizeFunc.apply(element.text(), oldFontSize));
                if (StringUtils.isNotEmpty(fontSize)) {
                    if (list == null) {
                        list = new ArrayList<>(2);
                    }
                    list.add(fontSize);
                    attrs.set(index, String.format("font-size: %s", fontSize));
                    element.attr("style", String.join(";", attrs) + ";");
                    isModified = true;
                }
            }
        }

        if (isModified) {
            return new Object[]{doc.body().html(), list};
        }
        return null;
    }

    public static class Count {
        private int itemTitle = 0;
        private int item = 0;

        public boolean isZero() {
            return itemTitle == 0 && item == 0;
        }
    }

    public static enum Type {
        ITEM_TITLE("itemTitle"),
        ITEM("item"),
        ;
        private final String value;

        Type(String value) {
            this.value = value;
        }
    }

    private void pop(HttpSession session, ModelAndView modelAndView, String name) throws Exception {
        Object value = session.getAttribute(name);
        if (value == null && "script".equals(name)) {
            value = new String(Files.readAllBytes(Paths.get("script.js")));
        }

        if (value != null) {
            session.removeAttribute(name);
            modelAndView.addObject(name, value);
        }
    }

    @RequestMapping("/themes")
    public ModelAndView themes(HttpSession session, String theme) throws Exception {
        ModelAndView modelAndView = new ModelAndView("themes/index");
        theme = StringUtils.trimToNull(theme);
        List<ThemesEntity> entities = null;
        if (StringUtils.isNotEmpty(theme)) {
            ThemesEntity entity = new ThemesEntity();
            entity.setTheme(theme);
            entities = themesDao.list(entity);
        } else {
            entities = Collections.emptyList();
        }
        modelAndView.addObject("theme", theme);
        modelAndView.addObject("entities", entities);
        pop(session, modelAndView, "text");
        pop(session, modelAndView, "error");
        return modelAndView;
    }

    @RequestMapping("/themes/{id}")
    public ModelAndView getThemes(@PathVariable("id") String id) {
        ModelAndView modelAndView = new ModelAndView("themes/detail");
        ThemesEntity entity = themesDao.getById(id);
        modelAndView.addObject("entity", entity);
        return modelAndView;
    }

    // 计算 flex
    @GetMapping("/themes/countFlex")
    public RedirectView countFlex(HttpSession session) {
        try {
            List<ThemesEntity> entities = themesDao.list(new ThemesEntity());
            Map<String, StringBuilder> map = new LinkedHashMap<>();
            for (ThemesEntity entity : entities) {
                String _id = entity.get_id();
                String theme = entity.getTheme();
                StringBuilder builder = map.get(theme);
                if (builder == null) {
                    builder = new StringBuilder();
                    map.put(theme, builder);
                }

                MapWrapper slide = new MapWrapper(JsonUtil.deserialize(entity.getContent(), Map.class));
                int quantity = getQuantity(slide);
                ThemesEntity updEntity = new ThemesEntity();
                updEntity.set_id(_id);
                updEntity.setQuantity(quantity);
                updEntity.setCoulm1(theme);
                themesDao.updById(updEntity);
                builder.append("\t").append(_id).append("\t").append(quantity).append("\n");
            }

            int i = 1;
            StringBuilder builder = new StringBuilder();
            for (Map.Entry<String, StringBuilder> entry : map.entrySet()) {
                builder.append(i++).append("、").append(entry.getKey()).append("\n").append(entry.getValue()).append("\n");
            }
            session.setAttribute("text", builder.toString());
        } catch (Exception e) {
            session.setAttribute("error", e.getMessage());
            e.printStackTrace();
        }
        return new RedirectView("/themes?theme=");
    }

    @SneakyThrows
    @PostMapping("/themes/inspect")
    public RedirectView inspectThemes(HttpSession session, @RequestParam("file") MultipartFile file) {
        String theme = null;
        try {
            byte[] bytes = file.getBytes();
            String text = new String(bytes, StandardCharsets.UTF_8);
            MapWrapper map = new MapWrapper(JsonUtil.deserialize(text, Map.class));
            ListWrapper slides = map.getList("slides");
            StringBuilder builder = new StringBuilder();
            builder.append(map.getString("title")).append("\t").append(humanizeBytes(bytes.length)).append("\n\n");
            for (MapWrapper slide : slides) {
                builder.append("【").append(slide.getString("id")).append("】").append(humanizeBytes(JsonUtil.serialize(slide.get()).length()));
                int itemTitleCount = 0;
                int base64SrcCount = 0;
                int base64SrcSize = 0;
                int base64PatternCount = 0;
                int base64PatternSize = 0;
                ListWrapper elements = slide.getList("elements");
                for (MapWrapper element : elements) {
                    String src = element.getString("src");
                    if (StringUtils.startsWith(src, "data:image/png;base64,")) {
                        base64SrcCount++;
                        base64SrcSize += src.getBytes(StandardCharsets.UTF_8).length;
                    }

                    String pattern = element.getString("pattern");
                    if (StringUtils.startsWith(pattern, "data:image/png;base64,")) {
                        base64PatternCount++;
                        base64PatternSize += pattern.getBytes(StandardCharsets.UTF_8).length;
                    }

                    if (hasItemTitle(element)) {
                        itemTitleCount += 1;
                    }
                }
                builder.append("\n\titemTitleCount\t").append(itemTitleCount);
                builder.append("\n\tbase64Src\t").append(base64SrcCount).append("\t").append(humanizeBytes(base64SrcSize));
                builder.append("\n\tbase64Pattern\t").append(base64PatternCount).append("\t").append(humanizeBytes(base64PatternSize));
                builder.append("\n\n");
            }
            session.setAttribute("text", builder.toString());
        } catch (Exception e) {
            session.setAttribute("error", e.getMessage());
            e.printStackTrace();
        }

        theme = StringUtils.trimToEmpty(theme);
        if (StringUtils.isNotEmpty(theme)) {
            theme = URLEncoder.encode(theme, StandardCharsets.UTF_8.name());
        }
        return new RedirectView("/themes?theme=" + theme);
    }

    @SneakyThrows
    @ResponseBody
    @PostMapping("/themes/addOrUpd")
    public Boolean addOrUpdThemes(HttpSession session, @RequestBody AddOrUpdThemesRequest request) {
        try {
            return addThemes(session, JsonUtil.serialize(request.getJson()));
        } catch (Exception e) {
            if (e.getMessage().startsWith("主题名称已存在")) {
                return updThemes(session, JsonUtil.serialize(request.getJson()));
            }
            throw e;
        }
    }

    @Data
    public static class AddOrUpdThemesRequest {
        private Map json;
    }

    @SneakyThrows
    @PostMapping("/themes/add")
    public RedirectView addThemes(HttpSession session, @RequestParam("file") MultipartFile file) {
        String theme = "";
        try {
            addThemes(session, new String(file.getBytes(), StandardCharsets.UTF_8));
            theme = Optional.ofNullable(session.getAttribute("theme")).map(Object::toString).map(String::trim).orElse("");
            if (StringUtils.isNotEmpty(theme)) {
                theme = URLEncoder.encode(theme, StandardCharsets.UTF_8.name());
            }
        } catch (Exception e) {
            session.setAttribute("error", e.getMessage());
            e.printStackTrace();
        } finally {
            session.removeAttribute("theme");
        }
        return new RedirectView("/themes?theme=" + theme);
    }

    public Boolean addThemes(HttpSession session, String text) {
        MapWrapper map = new MapWrapper(JsonUtil.deserialize(text, Map.class));
        String theme = StringUtils.trimToNull(map.getString("title"));
        session.setAttribute("theme", theme);
        Assert.notNull(theme, "未指定主题名称");

        ThemesEntity entity = themesDao.getByTheme(theme);
        Assert.isNull(entity, "主题名称已存在：" + theme);

        System.out.println(theme);

        ListWrapper slides = map.getList("slides");
        Map<String, Integer> idCountMap = new HashMap<>(slides.size(), 1f);
        for (MapWrapper slide : slides) {
            add(idCountMap, theme, slide);
        }
        return true;
    }

    @SneakyThrows
    @PostMapping("/themes/upd")
    public RedirectView updThemes(HttpSession session, @RequestParam("file") MultipartFile file) {
        String theme = "";
        try {
            updThemes(session, new String(file.getBytes(), StandardCharsets.UTF_8));
            theme = Optional.ofNullable(session.getAttribute("theme")).map(Object::toString).map(String::trim).orElse("");
            if (StringUtils.isNotEmpty(theme)) {
                theme = URLEncoder.encode(theme, StandardCharsets.UTF_8.name());
            }
        } catch (Exception e) {
            session.setAttribute("error", e.getMessage());
            e.printStackTrace();
        } finally {
            session.removeAttribute("theme");
        }
        return new RedirectView("/themes?theme=" + theme);
    }

    public Boolean updThemes(HttpSession session, String text) {
        MapWrapper map = new MapWrapper(JsonUtil.deserialize(text, Map.class));
        String theme = StringUtils.trimToNull(map.getString("title"));
        session.setAttribute("theme", theme);
        Assert.notNull(theme, "未指定主题名称");

        ThemesEntity entity = new ThemesEntity();
        entity.setTheme(theme);
        List<ThemesEntity> entities = themesDao.list(entity);
        Assert.isTrue(CollectionUtils.isNotEmpty(entities), "主题名称不存在：" + theme);

        System.out.println(theme);

        Map<String, Integer> idCountMap = new HashMap<>(entities.size(), 1f);

        Map<String, String> idMap = new HashMap<>(entities.size());
        for (ThemesEntity e : entities) {
            MapWrapper m = new MapWrapper(JsonUtil.deserialize(e.getContent(), Map.class));
            String id = m.getString("id");
            if (idMap.containsKey(id)) {
                id = e.get_id();
            }
            idMap.put(id, e.get_id());
        }

        ListWrapper slides = map.getList("slides");
        for (MapWrapper slide : slides) {
            String slideId = slide.getString("id");
            String _id = idMap.get(slideId);
            if (_id != null) {
                int quantity = getQuantity(slide);

                entity = new ThemesEntity();
                entity.set_id(_id);
                entity.setQuantity(quantity);
                entity.setColor(slide.getString("color"));
                entity.setPermission("2");
                entity.setCoulm1(theme);
                setContent(idCountMap, entity, slide);

                System.out.println(toString("修改", slide, quantity));
                themesDao.updById(entity);
                idMap.remove(slideId);
            } else {
                add(idCountMap, theme, slide);
            }
        }

        if (MapUtils.isNotEmpty(idMap)) {
            idMap.values().forEach(id -> themesDao.delById(id));
        }
        return true;
    }

    @ResponseBody
    @GetMapping("/themes/{theme}/text")
    public Map getThemesText(@PathVariable("theme") String theme) throws Exception {
        ThemesEntity entity = new ThemesEntity();
        entity.setTheme(theme);
        List<ThemesEntity> entities = themesDao.list(entity);
        if (CollectionUtils.isEmpty(entities)) {
            return Collections.emptyMap();
        }

        Map map = new HashMap(4, 1f);
        map.put("title", theme);
        map.put("width", 1000);
        map.put("height", 562.5);

        List<Map> slides = new ArrayList(entities.size());
        for (ThemesEntity e : entities) {
            slides.add(JsonUtil.deserialize(e.getContent(), Map.class));
        }
        map.put("slides", slides);
        return map;
    }

    @GetMapping("/themes/{theme}/download")
    public ResponseEntity<Resource> getBinaryById(@PathVariable("theme") String theme) throws Exception {
        Resource resource = new ByteArrayResource(JsonUtil.serializeAsBytes(getThemesText(theme)));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.builder("attachment").filename(URLEncoder.encode(theme + ".json", StandardCharsets.UTF_8.name())).build());
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setContentLength(resource.contentLength());
        return new ResponseEntity<>(resource, headers, HttpStatus.OK);
    }

    private int getQuantity(MapWrapper slide) {
        int quantity = 0;
        String type = slide.getString("type");
        if ("flex".equals(type)) {
            ListWrapper elements = slide.getList("elements");
            for (MapWrapper element : elements) {
                if (hasItemTitle(element)) {
                    quantity += 1;
                }
            }
        } else {
            quantity = 1;
        }

        return quantity;
    }

    private void add(Map<String, Integer> idCountMap, String theme, MapWrapper slide) {
        int quantity = getQuantity(slide);

        ThemesEntity entity = new ThemesEntity();
        entity.setId("");
        entity.setType(slide.getString("type"));
        setContent(idCountMap, entity, slide);
        entity.setQuantity(quantity);
        entity.setColor(slide.getString("color"));
        entity.setTheme(theme);
        entity.setPermission("2");
        entity.setCoulm1(theme);
        entity.setCoulm2("");
        entity.setCoulm3("");
        entity.setCoulm4("");
        entity.setCoulm5("");

        System.out.println(toString("新增", slide, quantity));
        themesDao.add(entity);
    }

    private void setContent(Map<String, Integer> idCountMap, ThemesEntity entity, MapWrapper slide) {
        ListWrapper elements = slide.getList("elements");
        for (MapWrapper element : elements) {
            String src = element.getString("src");
            if (StringUtils.startsWith(src, "data:image/png;base64,")) {
                upload(src.substring("data:image/png;base64,".length()));
            }

            String pattern = element.getString("pattern");
            if (StringUtils.startsWith(pattern, "data:image/png;base64,")) {
                upload(pattern.substring("data:image/png;base64,".length()));
            }
        }
        entity.setContent(JsonUtil.serialize(slide.get(), true));

        String id = slide.getString("id");
        Integer count = idCountMap.get(id);
        if (count == null) {
            count = 1;
        } else {
            slide.get().put("id", id + count++);
        }
        idCountMap.put(id, count);
    }

    private String upload(String base64) {
        MultiValueMap<String, Object> requestBody = new LinkedMultiValueMap<>();
        requestBody.add("form_key", "");
        requestBody.add("deletable", false);
        requestBody.add("app_id", "app_ka64reta60");
        requestBody.add("element_id", "app_ka64reta60");
        requestBody.add("file", new ByteArrayResource(Base64.getDecoder().decode(base64)) {
            @Override
            public String getFilename() {
                return "test.png";
            }
        });
        ResponseEntity<String> responseEntity = http.post("https://cyzt.yunxida.com/apps/api/v1/private/attachment/uploadImages", requestBody, String.class);
        String body = responseEntity.getBody();
//        MapWrapper body = new MapWrapper(responseEntity.getBody());
        System.out.println(body);
        // https://cyzt.yunxida.com/attachment/api/v1/private/download/a15104fb5b4243b8bb0c1015325cfcc6

        return null;
    }

    private String toString(String tag, MapWrapper slide, int quantity) {
        String unit = "KB";
        byte[] bytes = JsonUtil.serializeAsBytes(slide.get());
        float size = bytes.length * 1f / 1024;
        if (size > 1024) {
            size /= 1024;
            unit = "MB";
        }
        return String.format("【%s %-10s %-10s %s】%.2f %s", tag, slide.getString("type"), slide.getString("id"), quantity, size, unit);
    }

    // slides[
    //     elements[
    //         element {
    //             textType: itemTitle
    //             text: {
    //                 type: itemTitle
    //             }
    //         }
    //     ]
    // ]
    private boolean hasItemTitle(MapWrapper element) {
        if ("itemTitle".equals(element.getString("textType"))) {
            return true;
        }

        MapWrapper text = element.getMap("text");
        if ("itemTitle".equals(text.getString("type"))) {
            return true;
        }

        return false;
    }

    private String humanizeBytes(int size) {
        String unit = "KB";
        float fsize = size * 1f / 1024;
        if (fsize > 1024) {
            fsize /= 1024;
            unit = "MB";
        }
        return String.format("%.2f %s", fsize, unit);
    }

}
