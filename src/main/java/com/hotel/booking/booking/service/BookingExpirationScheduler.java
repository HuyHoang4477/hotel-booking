package com.hotel.booking.booking.service;

import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.repository.BookingRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quet dinh ky cac booking PENDING_PAYMENT da qua han giu cho (10 phut) ma
 * khach chua thanh toan -> hoan kho ve Availability Matrix va chuyen trang
 * thai EXPIRED. Day la manh ghep con lai de dam bao kho luon chinh xac du
 * khach dong tab, mat mang, hay don gian la khong thanh toan (muc 2.4 tai
 * lieu thiet ke).
 */
@Component
public class BookingExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingExpirationScheduler.class);

    private final BookingRepository bookingRepository;
    private final AvailabilityService availabilityService;
    private final org.springframework.transaction.support.TransactionTemplate transactions;

    public BookingExpirationScheduler(BookingRepository bookingRepository,
                                      AvailabilityService availabilityService,
                                      org.springframework.transaction.PlatformTransactionManager transactionManager) {
        this.bookingRepository = bookingRepository;
        this.availabilityService = availabilityService;
        this.transactions = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
    }

    @Scheduled(fixedDelayString = "${app.booking.expiration-scan-interval-seconds:60}000")
    public void releaseExpiredHolds() {
        List<Booking> expired = bookingRepository.findByStatusAndHoldExpiresAtBefore(
                BookingStatus.PENDING_PAYMENT, Instant.now());

        if (expired.isEmpty()) {
            return;
        }
        log.info("Tim thay {} booking PENDING_PAYMENT qua han, tien hanh hoan kho", expired.size());

        // Xu ly tung booking trong 1 transaction rieng (qua releaseOne) de 1 loi
        // khong lam that bai ca batch, va de moi lan Pessimistic Lock chi giu
        // trong pham vi nho, nhanh gon.
        for (Booking booking : expired) {
            try {
                releaseOne(booking.getId());
            } catch (Exception ex) {
                log.error("Loi khi release booking het han id={}: {}", booking.getId(), ex.getMessage(), ex);
            }
        }
    }

    @Transactional
    public void releaseOne(Long bookingId) {
        transactions.executeWithoutResult(tx -> expireLocked(bookingId));
    }

    private void expireLocked(Long bookingId) {
        Booking booking = bookingRepository.findLockedById(bookingId).orElse(null);
        // Kiem tra lai trang thai trong transaction rieng - tranh truong hop khach
        // vua kip thanh toan xong (confirm) dung luc scheduler chay toi booking nay.
        if (booking == null || booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            return;
        }

        int qty = booking.getRoomCount() != null ? booking.getRoomCount() : 1;
        availabilityService.release(
                booking.getRoomType().getId(), booking.getCheckIn(), booking.getCheckOut(), qty);
        booking.setStatus(BookingStatus.EXPIRED);
        bookingRepository.save(booking);
    }
}
