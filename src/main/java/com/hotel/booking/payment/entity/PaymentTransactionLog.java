package com.hotel.booking.payment.entity;

import com.hotel.booking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Luu lai toan bo payload tho (request gui di, response/IPN nhan ve) de
 * phuc vu doi soat va debug - muc 12.2 tai lieu thiet ke. Moi lan tao
 * thanh toan hoac nhan duoc 1 callback (return/IPN) se tao 1 dong moi
 * (khong ghi de) de giu day du lich su, ke ca khi VNPay goi IPN lai nhieu lan.
 */
@Entity
@Table(name = "payment_transaction_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransactionLog extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Column(name = "request_payload", columnDefinition = "TEXT")
    private String requestPayload;

    @Column(name = "response_payload", columnDefinition = "TEXT")
    private String responsePayload;

    @Column(name = "ipn_payload", columnDefinition = "TEXT")
    private String ipnPayload;
}