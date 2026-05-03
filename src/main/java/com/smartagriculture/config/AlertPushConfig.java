package com.smartagriculture.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "alert.push")
public class AlertPushConfig {
    
    private Boolean enableSms = true;
    private Boolean enableAppPush = true;
    private Boolean enableWebhook = true;
    
    private SmsConfig sms = new SmsConfig();
    private AppPushConfig appPush = new AppPushConfig();
    private WebhookConfig webhook = new WebhookConfig();
    
    @Data
    public static class SmsConfig {
        private String provider = "aliyun";
        private String accessKey = "your_access_key";
        private String secretKey = "your_secret_key";
        private String signName = "智慧农业监测系统";
        private String templateCode = "SMS_123456789";
    }
    
    @Data
    public static class AppPushConfig {
        private String provider = "jpush";
        private String appKey = "your_app_key";
        private String masterSecret = "your_master_secret";
    }
    
    @Data
    public static class WebhookConfig {
        private String url = "http://localhost:9090/webhook/alert";
        private Integer timeout = 5000;
    }
}
