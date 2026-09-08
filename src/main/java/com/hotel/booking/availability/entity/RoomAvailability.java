package com.hotel.booking.availability.entity;

import com.hotel.booking.common.BaseEntity;
import com.hotel.booking.inventory.entity.RoomType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Ma tran phong trong: 1 dong = 1 (RoomType, ngay cu the).
 * Day la NGUON SU THAT duy nhat ve so luong phong con ban duoc - khong
 * suy ra tu danh sach booking (xem muc 2.2 tai lieu thiet ke).
 */
@Entity
@Table(
        name = "room_availability",
        uniqueConstraints = @UniqueConstraint(columnNames = {"room_type_id", "date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomAvailability extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Column(name = "date", nullable = false)
    private LocalDate date;

    /** Tong so phong vat ly thuoc RoomType nay tai thoi diem sync (dong bo tu bang Room) */
    @Column(name = "total_count", nullable = false)
    private Integer totalCount;

    /** So phong con trong CO THE BAN - giam khi hold/booking, tang lai khi release/huy */
    @Column(name = "available_count", nullable = false)
    private Integer availableCount;
}