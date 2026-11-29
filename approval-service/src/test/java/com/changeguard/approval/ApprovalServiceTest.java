package com.changeguard.approval;

import com.changeguard.approval.ws.ApprovalDecision;
import com.changeguard.approval.ws.ApprovalStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceTest {

    @Mock
    ApprovalRecordRepository repository;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC);

    private ApprovalService serviceWithFreeze(String start, String end) {
        return new ApprovalService(repository, new FreezePolicy(start, end), clock);
    }

    @Test
    void approvesAChangeNeverSeenBefore() {
        ApprovalResult result = serviceWithFreeze("", "").requestApproval("1", "target-app", "alice");

        assertEquals(ApprovalDecision.APPROVED, result.decision());
        verify(repository).save(any(ApprovalRecord.class));
    }

    @Test
    void rejectsAnAlreadyApprovedChange_withoutFault() {
        when(repository.existsByChangeIdAndDecision("1", ApprovalDecision.APPROVED)).thenReturn(true);

        ApprovalResult result = serviceWithFreeze("", "").requestApproval("1", "target-app", "alice");

        assertEquals(ApprovalDecision.REJECTED, result.decision());
        assertTrue(result.reason().contains("deja approuve"));
        verify(repository).save(any(ApprovalRecord.class));
    }

    @Test
    void duringFreeze_throwsFault_andStillRecordsTheRefusal() {
        ApprovalService service = serviceWithFreeze("2026-12-05T00:00:00Z", "2026-12-06T00:00:00Z");

        assertThrows(ChangeFreezeException.class,
                () -> service.requestApproval("1", "target-app", "alice"));
        verify(repository).save(any(ApprovalRecord.class));
    }

    @Test
    void unknownChange_isNotRequested() {
        assertEquals(ApprovalStatus.NOT_REQUESTED, serviceWithFreeze("", "").getChangeStatus("99"));
    }

    @Test
    void status_isApproved_whenAnApprovalExists() {
        when(repository.existsByChangeIdAndDecision("1", ApprovalDecision.APPROVED)).thenReturn(true);

        assertEquals(ApprovalStatus.APPROVED, serviceWithFreeze("", "").getChangeStatus("1"));
    }

    @Test
    void status_isRejected_whenOnlyARefusalExists() {
        when(repository.existsByChangeIdAndDecision("1", ApprovalDecision.APPROVED)).thenReturn(false);
        when(repository.existsByChangeIdAndDecision("1", ApprovalDecision.REJECTED)).thenReturn(true);

        assertEquals(ApprovalStatus.REJECTED, serviceWithFreeze("", "").getChangeStatus("1"));
    }
}