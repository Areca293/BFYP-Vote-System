package com.example.vote;

import com.example.exception.CustomException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Before;
import org.junit.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.junit.Assert.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

public class WechatCodeExchangeTest {
    private static final String APP_ID = "wx0123456789abcdef";
    private MockRestServiceServer upstream;
    private WechatCodeExchange exchange;

    @Before
    public void setup() {
        RestTemplateBuilder builder = new RestTemplateBuilder()
                .additionalCustomizers(template -> upstream = MockRestServiceServer.bindTo(template).build());
        exchange = new WechatCodeExchange(builder, new ObjectMapper(), APP_ID, "fictional-secret");
    }

    @Test
    public void exchangesCodeAndUsesOnlyServerIdentity() {
        upstream.expect(requestTo("https://api.weixin.qq.com/sns/jscode2session"
                        + "?appid=" + APP_ID + "&secret=fictional-secret&js_code=test-code&grant_type=authorization_code"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"openid\":\"local-open-id\",\"session_key\":\"ignored\"}", MediaType.TEXT_PLAIN));
        WechatCodeExchange.Identity identity = exchange.exchange("test-code");
        assertEquals(APP_ID, identity.appId);
        assertEquals("local-open-id", identity.openId);
        upstream.verify();
    }

    @Test
    public void mapsExpiredCodeWithoutLeakingUpstreamDetails() {
        upstream.expect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"errcode\":40163,\"errmsg\":\"provider details\"}", MediaType.APPLICATION_JSON));
        requireError("INVALID_WECHAT_CODE", () -> exchange.exchange("already-used"));
        upstream.verify();
    }

    @Test
    public void rejectsUnconfiguredAndMalformedCodesBeforeRequests() {
        WechatCodeExchange missing = new WechatCodeExchange(new RestTemplateBuilder(), new ObjectMapper(), "", "");
        requireError("WECHAT_UNCONFIGURED", () -> missing.exchange("test-code"));
        requireError("INVALID_WECHAT_CODE", () -> exchange.exchange("invalid code"));
        upstream.verify();
    }

    @Test
    public void mapsHttpErrorsToAStatusWithNoCredentials() {
        upstream.expect(method(HttpMethod.GET)).andRespond(withServerError());
        requireError("WECHAT_UNAVAILABLE", () -> exchange.exchange("test-code"));
        upstream.verify();
    }

    private static void requireError(String expected, Runnable action) {
        try {
            action.run();
            fail("Expected " + expected);
        } catch (CustomException error) {
            assertEquals(expected, error.getCode());
            assertFalse(error.getMsg().contains("fictional-secret"));
            assertFalse(error.getMsg().contains("provider details"));
        }
    }
}
