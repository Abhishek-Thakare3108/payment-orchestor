package com.zetheta.paymentorchestrator.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "gateway")
@Getter
@Setter
public class GatewayProperties {

    private Stripe   stripe   = new Stripe();
    private Razorpay razorpay = new Razorpay();
    private PayU     payu     = new PayU();
    private Upi      upi      = new Upi();

    @Getter @Setter
    public static class Stripe {
        private String apiKey;
        private String baseUrl;
        private String webhookSecret;
    }

    @Getter @Setter
    public static class Razorpay {
        private String keyId;
        private String keySecret;
        private String baseUrl;
        private String webhookSecret;
    }

    @Getter @Setter
    public static class PayU {
        private String merchantKey;
        private String merchantSalt;
        private String baseUrl;
    }

    @Getter @Setter
    public static class Upi {
        private String vpa;
        private String baseUrl;
    }
}
