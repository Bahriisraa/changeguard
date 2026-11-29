package com.changeguard.change.client.approval;

import com.changeguard.change.client.ApprovalClient;
import com.changeguard.change.client.ApprovalResult;
import com.changeguard.change.client.approval.ws.ApprovalDecision;
import com.changeguard.change.client.approval.ws.RequestApprovalRequest;
import com.changeguard.change.client.approval.ws.RequestApprovalResponse;
import com.changeguard.change.error.ChangeFreezeException;
import com.changeguard.change.error.DependencyUnavailableException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

@Component
@Profile("!mock")
public class SoapApprovalClient implements ApprovalClient {

    private static final String FREEZE_FAULT = "ChangeFreezeFault";

    private final WebServiceTemplate template;

    public SoapApprovalClient(WebServiceTemplate approvalWebServiceTemplate) {
        this.template = approvalWebServiceTemplate;
    }

    @Override
    public ApprovalResult requestApproval(Long changeId, String targetService, String requestedBy) {
        RequestApprovalRequest request = new RequestApprovalRequest();
        request.setChangeId(String.valueOf(changeId)); // le contrat SOAP utilise xs:string
        request.setTargetService(targetService);
        request.setRequestedBy(requestedBy);
        try {
            RequestApprovalResponse response =
                    (RequestApprovalResponse) template.marshalSendAndReceive(request);
            return new ApprovalResult(
                    response.getDecision() == ApprovalDecision.APPROVED, response.getReason());
        } catch (SoapFaultClientException e) {
            if (e.getFaultCode() != null && FREEZE_FAULT.equals(e.getFaultCode().getLocalPart())) {
                throw new ChangeFreezeException(e.getFaultStringOrReason());
            }
            throw new DependencyUnavailableException("approval-service : erreur SOAP inattendue", e);
        } catch (WebServiceClientException e) {
            throw new DependencyUnavailableException("approval-service injoignable ou trop lent", e);
        }
    }
}