package com.changeguard.approval;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

import com.changeguard.approval.ws.ApprovalStatus;
import com.changeguard.approval.ws.GetChangeStatusRequest;
import com.changeguard.approval.ws.GetChangeStatusResponse;
import com.changeguard.approval.ws.RequestApprovalRequest;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "freeze.start=2000-01-01T00:00:00Z",
                "freeze.end=2100-01-01T00:00:00Z",
                "spring.datasource.url=jdbc:h2:mem:approval-freeze;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
        })
@ActiveProfiles("test")
class ApprovalFreezeIntegrationTest {

    @LocalServerPort
    int port;

    private WebServiceTemplate template;

    @BeforeEach
    void setUp() throws Exception {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("com.changeguard.approval.ws");
        marshaller.afterPropertiesSet();

        template = new WebServiceTemplate();
        template.setMarshaller(marshaller);
        template.setUnmarshaller(marshaller);
        template.setDefaultUri("http://localhost:" + port + "/ws");
    }

    @Test
    void duringFreeze_clientReceivesChangeFreezeFault_andRefusalIsRecorded() {
        RequestApprovalRequest request = new RequestApprovalRequest();
        request.setChangeId("f-1");
        request.setTargetService("target-app");
        request.setRequestedBy("alice");

        SoapFaultClientException fault = assertThrows(SoapFaultClientException.class,
                () -> template.marshalSendAndReceive(request));
        assertEquals("ChangeFreezeFault", fault.getFaultCode().getLocalPart());

        // le refus "gel" est bien enregistre malgre l'exception (noRollbackFor)
        GetChangeStatusRequest statusRequest = new GetChangeStatusRequest();
        statusRequest.setChangeId("f-1");
        GetChangeStatusResponse status =
                (GetChangeStatusResponse) template.marshalSendAndReceive(statusRequest);
        assertEquals(ApprovalStatus.REJECTED, status.getStatus());
    }
}