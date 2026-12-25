package cloud.ohiyou.service.push.impl;

import cloud.ohiyou.config.EnvConfig;
import cloud.ohiyou.constant.PushPlatform;
import cloud.ohiyou.service.push.AbstractPushStrategy;
import com.alibaba.fastjson2.JSON;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bark 推送策略
 * <p>
 * 环境变量 BARK_URL 支持两种写法：
 * 1. 完整推送地址（官方或自部署）：https://api.day.app/你的DeviceKey
 * 2. 仅 DeviceKey：自动拼接 https://api.day.app/
 * <p>
 * 分组配置：
 * BARK_GROUP          分组名称，默认 HiFiNi
 * BARK_GROUP_BY_STATUS 设为 1 时按签到结果追加 -成功 / -失败 后缀
 *
 * @author ohiyou
 */
public class BarkPushStrategy extends AbstractPushStrategy {

    private static final String DEFAULT_BARK_SERVER = "https://api.day.app/";
    private static final String DEFAULT_GROUP = "HiFiNi";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    public BarkPushStrategy(OkHttpClient client) {
        super(client, PushPlatform.BARK);
    }

    @Override
    protected void doPush(String title, String message) throws Exception {
        String raw = EnvConfig.get().getBarkUrl().trim();
        String url = raw.startsWith("http://") || raw.startsWith("https://")
                ? raw : DEFAULT_BARK_SERVER + raw;

        String group = EnvConfig.get().getBarkGroup();
        if (group == null || group.trim().isEmpty()) {
            group = DEFAULT_GROUP;
        }
        if ("1".equals(EnvConfig.get().getBarkGroupByStatus())) {
            group = group + (title != null && title.contains("失败") ? "-失败" : "-成功");
        }

        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("title", title);
        payload.put("body", message);
        payload.put("group", group);

        Request request = new Request.Builder()
                .url(url)
                .post(RequestBody.create(JSON.toJSONString(payload), JSON_MEDIA_TYPE))
                .build();

        try (Response response = executeRequest(request)) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("Bark 响应异常: " + response.code());
            }
        }
    }
}
