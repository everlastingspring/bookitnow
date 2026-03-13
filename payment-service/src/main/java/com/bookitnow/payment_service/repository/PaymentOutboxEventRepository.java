package com.bookitnow.payment_service.repository;

import com.bookitnow.payment_service.entity.OutboxStatus;
import com.bookitnow.payment_service.entity.PaymentOutboxEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentOutboxEventRepository extends JpaRepository<PaymentOutboxEvent, UUID> {
    List<PaymentOutboxEvent> findTop20ByStatusInOrderByCreatedAtAsc(List<OutboxStatus> statuses);
}
