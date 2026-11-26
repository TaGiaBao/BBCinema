package com.bbcinema.service;

import com.bbcinema.entity.AuditLog;
import com.bbcinema.entity.enums.Role;
import com.bbcinema.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuditServiceTest {

    private final AuditLogRepository repository = mock(AuditLogRepository.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-21T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
    private final AuditService service = new AuditService(repository, clock, transactionManager);

    private final AuditService.Entry entry = new AuditService.Entry(1L, " staff@bbcinema.vn ", Role.STAFF,
            "Soát vé", "code=K7M2QX9P", "x".repeat(600), true, "POST", "/staff/checkin", "127.0.0.1");

    @BeforeEach
    void setUp() {
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    }

    @Test
    void savesTheEntryInItsOwnTransaction() {
        service.record(entry);

        ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(definition.capture());
        assertThat(definition.getValue().getPropagationBehavior())
                .isEqualTo(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        ArgumentCaptor<AuditLog> row = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(row.capture());
        assertThat(row.getValue().getActorEmail()).isEqualTo("staff@bbcinema.vn");
        assertThat(row.getValue().getDetail()).hasSize(AuditLog.DETAIL_LENGTH).endsWith("…");
        assertThat(row.getValue().getCreatedAt()).hasToString("2026-11-21T10:00");
        verify(transactionManager).commit(any());
    }

    @Test
    void aFailedInsertDoesNotReachTheCaller() {
        when(repository.save(any())).thenThrow(new DataAccessResourceFailureException("database down"));

        assertThatCode(() -> service.record(entry)).doesNotThrowAnyException();
        verify(transactionManager).rollback(any());
    }

    @Test
    void aFailedCommitDoesNotReachTheCaller() {
        doThrow(new UnexpectedRollbackException("rolled back")).when(transactionManager).commit(any());

        assertThatCode(() -> service.record(entry)).doesNotThrowAnyException();
    }
}
