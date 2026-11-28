package com.changeguard.change.service;

import com.changeguard.change.client.*;
import com.changeguard.change.domain.*;
import com.changeguard.change.error.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeploymentServiceTest {

    @Mock ChangeStore store;
    @Mock ApprovalClient approval;
    @Mock HealthClient health;
    DeploymentService service;

    @BeforeEach
    void init() {
        service = new DeploymentService(store, approval, health, 0);
    }

    @Test
    void gelRejetteSansLireLaSante() {
        givenChange(ChangeStatus.PENDING_APPROVAL);
        when(approval.requestApproval(1L, "target-app", "p1"))
                .thenThrow(new ChangeFreezeException("gel"));

        assertThrows(ChangeRejectedException.class, () -> service.deploy(1L));

        verify(store).moveTo(1L, ChangeStatus.REJECTED);
        verifyNoInteractions(health);
    }

    @Test
    void approbationIndisponibleNeChangePasLEtat() {
        givenChange(ChangeStatus.PENDING_APPROVAL);
        when(approval.requestApproval(1L, "target-app", "p1"))
                .thenThrow(new DependencyUnavailableException("panne", null));

        assertThrows(DependencyUnavailableException.class, () -> service.deploy(1L));

        verify(store, never()).moveTo(anyLong(), any());
    }

    @Test
    void etatTermineRefuseLeDeploiement() {
        givenChange(ChangeStatus.COMPLETED);

        assertThrows(InvalidStateException.class, () -> service.deploy(1L));

        verifyNoInteractions(approval, health);
    }

    @Test
    void repriseSauteLesVaguesReussies() {
        givenChange(ChangeStatus.PAUSED);
        Wave done = new Wave(1L, 1);
        done.finish(WaveStatus.SUCCEEDED, 1.0);
        when(store.getOrCreateWaves(1L, List.of(1, 10, 100)))
                .thenReturn(List.of(done, new Wave(1L, 10), new Wave(1L, 100)));
        when(health.getServiceHealth("target-app"))
                .thenReturn(new HealthSnapshot(HealthState.SAIN, 1.0, 100));

        service.deploy(1L);

        verify(health, times(2)).getServiceHealth("target-app");
        verify(store).moveTo(1L, ChangeStatus.COMPLETED);
        verifyNoInteractions(approval);
    }

    @Test
    void santeIndisponibleMetEnPause() {
        givenChange(ChangeStatus.PAUSED);
        when(store.getOrCreateWaves(1L, List.of(1, 10, 100)))
                .thenReturn(List.of(new Wave(1L, 1)));
        when(health.getServiceHealth("target-app"))
                .thenThrow(new DependencyUnavailableException("panne", null));

        assertThrows(DependencyUnavailableException.class, () -> service.deploy(1L));

        verify(store).finishWave(null, WaveStatus.FAILED, null);
        verify(store).moveTo(1L, ChangeStatus.PAUSED);
    }

    private void givenChange(ChangeStatus status) {
        Change change = mock(Change.class);
        lenient().when(change.getId()).thenReturn(1L);
        lenient().when(change.getTargetService()).thenReturn("target-app");
        lenient().when(change.getRequestedBy()).thenReturn("p1");
        when(change.getStatus()).thenReturn(status);
        when(store.get(1L)).thenReturn(change);
    }
}
