package com.changeguard.approval;

import com.changeguard.approval.ws.ApprovalDecision;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@ActiveProfiles("test")
class ApprovalRecordUniquenessTest {

    @Autowired
    ApprovalRecordRepository repository;

    private ApprovalRecord record(String changeId, ApprovalDecision decision) {
        return new ApprovalRecord(changeId, "target-app", "alice", decision, "test", Instant.now());
    }

    @Test
    void secondApprovalForTheSameChange_isRefusedByTheDatabase() {
        repository.saveAndFlush(record("u-1", ApprovalDecision.APPROVED));

        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(record("u-1", ApprovalDecision.APPROVED)));
    }

    @Test
    void severalRefusalsForTheSameChange_areAllowed() {
        repository.saveAndFlush(record("u-2", ApprovalDecision.REJECTED));

        assertDoesNotThrow(() -> repository.saveAndFlush(record("u-2", ApprovalDecision.REJECTED)));
    }
}