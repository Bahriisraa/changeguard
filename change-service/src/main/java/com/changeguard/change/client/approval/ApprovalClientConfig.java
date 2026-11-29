package com.changeguard.change.client.approval;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webservices.client.HttpWebServiceMessageSenderBuilder;
import org.springframework.boot.webservices.client.WebServiceTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.WebServiceMessageSender;

import java.time.Duration;

@Configuration
@Profile("!mock")
public class ApprovalClientConfig {

    @Bean
    public Jaxb2Marshaller approvalMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("com.changeguard.change.client.approval.ws");
        return marshaller;
    }

    @Bean
    public WebServiceTemplate approvalWebServiceTemplate(
            WebServiceTemplateBuilder builder,
            Jaxb2Marshaller approvalMarshaller,
            @Value("${APPROVAL_SOAP_URL:http://localhost:8083/ws}") String url,
            @Value("${APPROVAL_SOAP_TIMEOUT_MS:2000}") long timeoutMs) {

        // timeouts explicites : connexion (service injoignable) et lecture (service trop lent)
        WebServiceMessageSender sender = new HttpWebServiceMessageSenderBuilder()
                .setConnectTimeout(Duration.ofMillis(timeoutMs))
                .setReadTimeout(Duration.ofMillis(timeoutMs))
                .build();

        return builder
                .setMarshaller(approvalMarshaller)
                .setUnmarshaller(approvalMarshaller)
                .messageSenders(sender)
                .setDefaultUri(url)
                .build();
    }
}