package com.changeguard.change.client.approval;

import com.changeguard.change.error.ChangeFreezeException;
import com.changeguard.change.error.DependencyUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webservices.client.WebServiceTemplateBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.test.client.MockWebServiceServer;
import org.springframework.xml.transform.StringSource;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.ws.test.client.RequestMatchers.anything;
import static org.springframework.ws.test.client.ResponseCreators.withPayload;
import static org.springframework.ws.test.client.ResponseCreators.withSoapEnvelope;

class SoapApprovalClientTest {

    private static final String NS = "http://changeguard.example.com/approval/v1";

    private Jaxb2Marshaller marshaller;
    private MockWebServiceServer server;
    private SoapApprovalClient client;

    @BeforeEach
    void setUp() throws Exception {
        marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("com.changeguard.change.client.approval.ws");
        marshaller.afterPropertiesSet();

        WebServiceTemplate template = new WebServiceTemplate();
        template.setMarshaller(marshaller);
        template.setUnmarshaller(marshaller);
        template.setDefaultUri("http://localhost/ws");

        server = MockWebServiceServer.createServer(template);
        client = new SoapApprovalClient(template);
    }

    private static String response(String decision, String reason) {
        return "<ap:RequestApprovalResponse xmlns:ap='" + NS + "'>"
                + "<ap:decision>" + decision + "</ap:decision><ap:reason>" + reason + "</ap:reason>"
                + "</ap:RequestApprovalResponse>";
    }

    @Test
    void approved() {
        server.expect(anything()).andRespond(withPayload(new StringSource(response("APPROVED", "ok"))));

        assertTrue(client.requestApproval(1L, "target-app", "alice").approved());
        server.verify();
    }

    @Test
    void rejected() {
        server.expect(anything()).andRespond(withPayload(new StringSource(response("REJECTED", "deja approuve"))));

        assertFalse(client.requestApproval(1L, "target-app", "alice").approved());
        server.verify();
    }

    @Test
    void freezeFault_becomesChangeFreezeException() throws Exception {
        server.expect(anything()).andRespond(withSoapEnvelope(new ClassPathResource("freeze-fault.xml")));

        assertThrows(ChangeFreezeException.class, () -> client.requestApproval(1L, "target-app", "alice"));
    }

    @Test
    void slowService_becomesDependencyUnavailableException() throws Exception {
        HttpServer slow = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        slow.createContext("/ws", exchange -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ignored) {
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        slow.start();
        try {
            WebServiceTemplate real = new ApprovalClientConfig().approvalWebServiceTemplate(
                    new WebServiceTemplateBuilder(), marshaller,
                    "http://localhost:" + slow.getAddress().getPort() + "/ws", 300);
            SoapApprovalClient slowClient = new SoapApprovalClient(real);

            assertThrows(DependencyUnavailableException.class,
                    () -> slowClient.requestApproval(1L, "target-app", "alice"));
        } finally {
            slow.stop(0);
        }
    }
}