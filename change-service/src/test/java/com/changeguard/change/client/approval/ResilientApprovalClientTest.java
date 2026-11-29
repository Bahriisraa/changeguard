package com.changeguard.change.client.approval;

import com.changeguard.change.client.HealthClient;
import com.changeguard.change.error.ChangeFreezeException;
import com.changeguard.change.error.DependencyUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class ResilientApprovalClientTest {

    @Autowired ResilientApprovalClient client;
    @MockBean SoapApprovalClient soap;
    @MockBean HealthClient health;

    @Test
    void panneReessayeePuisIndisponible() {
        when(soap.requestApproval(1L, "target-app", "p1"))
                .thenThrow(new DependencyUnavailableException("panne", null));

        assertThrows(DependencyUnavailableException.class,
                () -> client.requestApproval(1L, "target-app", "p1"));

        verify(soap, atLeast(2)).requestApproval(1L, "target-app", "p1");
    }

    @Test
    void gelResteUnGel() {
        when(soap.requestApproval(2L, "target-app", "p1"))
                .thenThrow(new ChangeFreezeException("gel"));

        assertThrows(ChangeFreezeException.class,
                () -> client.requestApproval(2L, "target-app", "p1"));
    }
}
