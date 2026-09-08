package com.hotel.booking.booking.service;

import com.hotel.booking.config.BookingProperties;
import java.time.Duration;
import java.time.LocalDate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Lop khoa MEM (soft-lock) tren Redis - muc 7.1 tai lieu thiet ke.
 *
 * QUAN TRONG: day KHONG PHAI lop chong Race Condition chinh. Lop chinh la
 * Pessimistic Lock tren PostgreSQL trong AvailabilityService.reserve().
 * Redis lock o day chi phuc vu 2 muc dich phu:
 *   1) Chan 1 user vo tinh bam "Giu phong" nhieu lan lien tiep cho cung 1
 *      slot (double-submit) trong luc request truoc con dang xu ly.
 *   2) Cho FE 1 nguon de dem nguoc thoi gian giu cho con lai (TTL cua key).
 */
@Service
public class RoomLockService {

    private static final String KEY_PREFIX = "lock:booking:";

    private final StringRedisTemplate redisTemplate;
    private final BookingProperties bookingProperties;

    public RoomLockService(StringRedisTemplate redisTemplate, BookingProperties bookingProperties) {
        this.redisTemplate = redisTemplate;
        this.bookingProperties = bookingProperties;
    }

    /** @return true neu acquire thanh cong, false neu user nay da co 1 lock dang hoat dong cho cung slot */
    public boolean tryAcquire(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, Long userId) {
        String key = buildKey(roomTypeId, checkIn, checkOut, userId);
        Boolean success = redisTemplate.opsForValue().setIfAbsent(
                key, "1", Duration.ofMinutes(bookingProperties.getHoldDurationMinutes()));
        return Boolean.TRUE.equals(success);
    }

    public void release(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, Long userId) {
        redisTemplate.delete(buildKey(roomTypeId, checkIn, checkOut, userId));
    }

    private String buildKey(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, Long userId) {
        return KEY_PREFIX + roomTypeId + ":" + checkIn + "_" + checkOut + ":" + userId;
    }
}