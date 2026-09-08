package com.hotel.booking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotel.booking.booking.dto.HoldBookingRequest;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.booking.service.BookingService;
import com.hotel.booking.common.exception.OutOfStockException;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.Room;
import com.hotel.booking.inventory.entity.RoomStatus;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.HotelRepository;
import com.hotel.booking.inventory.repository.RoomRepository;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import com.hotel.booking.user.entity.Role;
import com.hotel.booking.user.entity.RoleName;
import com.hotel.booking.user.entity.User;
import com.hotel.booking.user.entity.UserStatus;
import com.hotel.booking.user.repository.RoleRepository;
import com.hotel.booking.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * DEMO TRONG TAM cua toan bo he thong (muc 2.4 & muc 9 tai lieu thiet ke):
 * Ban 20 thread cung goi BookingService.hold() cho CUNG 1 RoomType/ngay chi
 * con dung 1 phong trong -> ky vong dung 1 thread thanh cong, 19 thread con
 * lai nhan OutOfStockException. Neu co >= 2 thread thanh cong nghia la co
 * Race Condition (loi thiet ke), test se FAIL.
 */
@Testcontainers
@SpringBootTest
class BookingRaceConditionIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("hotel_booking_test")
            .withUsername("test")
            .withPassword("test");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private BookingService bookingService;
    @Autowired
    private HotelRepository hotelRepository;
    @Autowired
    private RoomTypeRepository roomTypeRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private com.hotel.booking.availability.service.AvailabilityService availabilityService;

    private RoomType roomType;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private static final int CONCURRENT_USERS = 20;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        roomRepository.deleteAll();
        roomTypeRepository.deleteAll();
        hotelRepository.deleteAll();
        userRepository.deleteAll();

        Hotel hotel = hotelRepository.save(Hotel.builder()
                .name("Test Hotel").address("123 Test St").phone("0900000000").active(true).build());

        roomType = roomTypeRepository.save(RoomType.builder()
                .hotel(hotel).name("Deluxe").description("Test room type")
                .standardOccupancy(2).maxOccupancy(4)
                .basePricePerNight(new BigDecimal("500000"))
                .build());

        // CHI 1 phong duy nhat -> diem tranh chap chinh cua test
        roomRepository.save(Room.builder()
                .roomType(roomType).roomNumber("101").floor(1).status(RoomStatus.AVAILABLE).build());

        checkIn = LocalDate.now().plusDays(10);
        checkOut = checkIn.plusDays(2);

        availabilityService.syncCapacityForRoomType(roomType.getId());
    }

    @Test
    void chiDungMotTrongNhieuRequestDongThoiDuocGiuPhongCuoiCung() throws InterruptedException {
        Role guestRole = roleRepository.findByName(RoleName.ROLE_GUEST).orElseThrow();

        List<User> users = new ArrayList<>();
        for (int i = 0; i < CONCURRENT_USERS; i++) {
            users.add(userRepository.save(User.builder()
                    .fullName("Guest " + i)
                    .email("guest" + i + "@test.local")
                    .passwordHash(passwordEncoder.encode("Password123"))
                    .status(UserStatus.ACTIVE)
                    .role(guestRole)
                    .build()));
        }

        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_USERS);
        CountDownLatch readyLatch = new CountDownLatch(CONCURRENT_USERS);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(CONCURRENT_USERS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger outOfStockCount = new AtomicInteger(0);

        for (User user : users) {
            pool.submit(() -> {
                try {
                    readyLatch.countDown();
                    startLatch.await(); // dam bao tat ca thread bam "Giu phong" gan nhu cung 1 luc

                    HoldBookingRequest request = new HoldBookingRequest();
                    request.setRoomTypeId(roomType.getId());
                    request.setCheckIn(checkIn);
                    request.setCheckOut(checkOut);
                    request.setGuestCount(2);

                    bookingService.hold(user.getId(), request);
                    successCount.incrementAndGet();
                } catch (OutOfStockException ex) {
                    outOfStockCount.incrementAndGet();
                } catch (Exception ex) {
                    // Loi khac (khong mong doi) - de lo ra ngoai qua log de de debug
                    ex.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await(10, TimeUnit.SECONDS);
        startLatch.countDown(); // "no sung" cho ca 20 thread cung chay
        boolean finished = doneLatch.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(finished).as("Tat ca thread phai hoan thanh trong 30s").isTrue();
        assertThat(successCount.get())
                .as("Dung 1 trong %d request dong thoi duoc thanh cong voi phong cuoi cung", CONCURRENT_USERS)
                .isEqualTo(1);
        assertThat(outOfStockCount.get()).isEqualTo(CONCURRENT_USERS - 1);
    }
}