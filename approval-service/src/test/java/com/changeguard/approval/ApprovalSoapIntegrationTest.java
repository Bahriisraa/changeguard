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

import com.changeguard.approval.ws.ApprovalDecision;
import com.changeguard.approval.ws.ApprovalStatus;
import com.changeguard.approval.ws.GetChangeStatusRequest;
import com.changeguard.approval.ws.GetChangeStatusResponse;
import com.changeguard.approval.ws.RequestApprovalRequest;
import com.changeguard.approval.ws.RequestApprovalResponse;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"freeze.start=", "freeze.end="})
@ActiveProfiles("test")
class ApprovalSoapIntegrationTest {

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

    private RequestApprovalRequest request(String changeId) {
        RequestApprovalRequest r = new RequestApprovalRequest();
        r.setChangeId(changeId);
        r.setTargetService("target-app");
        r.setRequestedBy("alice");
        return r;
    }

    @Test
    void approve_thenRepeat_isRejected_andStatusStaysApproved() {
        RequestApprovalResponse first =
                (RequestApprovalResponse) template.marshalSendAndReceive(request("it-1"));
        assertEquals(ApprovalDecision.APPROVED, first.getDecision());

        RequestApprovalResponse second =
                (RequestApprovalResponse) template.marshalSendAndReceive(request("it-1"));
        assertEquals(ApprovalDecision.REJECTED, second.getDecision());

        GetChangeStatusRequest statusRequest = new GetChangeStatusRequest();
        statusRequest.setChangeId("it-1");
        GetChangeStatusResponse status =
                (GetChangeStatusResponse) template.marshalSendAndReceive(statusRequest);
        assertEquals(ApprovalStatus.APPROVED, status.getStatus());
    }

    @Test
    void unknownChange_isNotRequested() {
        GetChangeStatusRequest statusRequest = new GetChangeStatusRequest();
        statusRequest.setChangeId("never-seen");
        GetChangeStatusResponse status =
                (GetChangeStatusResponse) template.marshalSendAndReceive(statusRequest);
        assertEquals(ApprovalStatus.NOT_REQUESTED, status.getStatus());
    }

    @Test
    void invalidRequest_isRefusedByXsdValidation() {
        RequestApprovalRequest bad = request("it-2");
        bad.setRequestedBy(""); // viole minLength = 1

        SoapFaultClientException fault = assertThrows(SoapFaultClientException.class,
                () -> template.marshalSendAndReceive(bad));
        assertEquals("Client", fault.getFaultCode().getLocalPart());
    }
}