package com.example.vote;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;

import static com.example.vote.VoteRules.error;

@Service
public class WechatCodeExchange {
    private static final String CODE_ENDPOINT = "https://api.weixin.qq.com/sns/jscode2session";
    private final RestTemplate http;
    private final String appId;
    private final String appSecret;
    private final ObjectMapper json;

    public WechatCodeExchange(RestTemplateBuilder builder, ObjectMapper json,
                              @Value("${BFYP_WECHAT_APP_ID:}") String appId,
                              @Value("${BFYP_WECHAT_APP_SECRET:}") String appSecret) {
        this.http = builder.setConnectTimeout(Duration.ofSeconds(4)).setReadTimeout(Duration.ofSeconds(5)).build();
        this.json = json;
        this.appId = appId.trim();
        this.appSecret = appSecret.trim();
    }

    public boolean configured() {
        return appId.matches("wx[A-Za-z0-9]{16}") && !appSecret.isEmpty();
    }

    public Identity exchange(String code) {
        if (!configured()) throw error("WECHAT_UNCONFIGURED", "服务端尚未配置微信登录");
        if (code == null || !code.matches("[A-Za-z0-9_-]{1,256}")) {
            throw error("INVALID_WECHAT_CODE", "微信登录凭证无效，请重试");
        }
        URI url = UriComponentsBuilder.fromHttpUrl(CODE_ENDPOINT)
                .queryParam("appid", "{appId}").queryParam("secret", "{secret}").queryParam("js_code", "{code}")
                .queryParam("grant_type", "authorization_code")
                .encode().buildAndExpand(appId, appSecret, code).toUri();
        JsonNode response;
        try {
            String body = http.getForObject(url, String.class);
            response = body == null ? null : json.readTree(body);
        } catch (RestClientException | IOException ex) {
            // HTTP client exceptions can contain the complete request URL, including the secret.
            throw error("WECHAT_UNAVAILABLE", "暂时无法连接微信登录服务，请重试");
        }
        if (response == null || !response.isObject()) {
            throw error("WECHAT_UNAVAILABLE", "微信登录服务暂时不可用");
        }
        int errorCode = response.path("errcode").asInt();
        if (errorCode == 40029 || errorCode == 40163) {
            throw error("INVALID_WECHAT_CODE", "微信登录凭证已失效，请重新登录");
        }
        String openId = response.path("openid").asText("");
        if (errorCode != 0 || !openId.matches("[A-Za-z0-9_-]{1,128}")) {
            throw error("WECHAT_UNAVAILABLE", "微信登录暂不可用，请检查小程序配置后重试");
        }
        return new Identity(appId, openId);
    }

    public static final class Identity {
        final String appId;
        final String openId;

        Identity(String appId, String openId) {
            this.appId = appId;
            this.openId = openId;
        }
    }
}
