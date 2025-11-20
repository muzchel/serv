package etnotour.demo.controller;

import etnotour.demo.model.Booking;
import etnotour.demo.model.Tour;
import etnotour.demo.model.User;
import etnotour.demo.repository.BookingRepository;
import etnotour.demo.repository.TourRepository;
import etnotour.demo.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class BookingController {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final TourRepository tourRepository;

    public BookingController(BookingRepository bookingRepository,
                             UserRepository userRepository,
                             TourRepository tourRepository) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.tourRepository = tourRepository;
    }

    // ✅ Получить все бронирования (для админа)
    @GetMapping
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    // ✅ Создать новое бронирование
    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody Booking booking) {
        try {
            // Проверяем наличие пользователя и тура
            User user = userRepository.findById(booking.getUser().getId())
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
            Tour tour = tourRepository.findById(booking.getTour().getId())
                    .orElseThrow(() -> new RuntimeException("Тур не найден"));

            booking.setUser(user);
            booking.setTour(tour);

            // Если дата не передана — ставим сегодняшнюю
            if (booking.getBookedAt() == null) {
                booking.setBookedAt(LocalDate.now());
            }

            // Статус по умолчанию
            if (booking.getStatus() == null) {
                booking.setStatus("ожидает подтверждения");
            }

            Booking saved = bookingRepository.save(booking);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка при бронировании: " + e.getMessage());
        }
    }

    // ✅ Получить бронирования конкретного пользователя
@GetMapping("/user/{userId}")
public ResponseEntity<?> getBookingsByUser(@PathVariable Long userId) {
    List<Booking> bookings = bookingRepository.findAll().stream()
            .filter(b -> b.getUser() != null && b.getUser().getId().equals(userId))
            .peek(b -> {
                // Принудительно подгружаем тур из базы
                if (b.getTour() != null) {
                    Tour fullTour = tourRepository.findById(b.getTour().getId()).orElse(null);
                    b.setTour(fullTour);
                }

                // Принудительно подгружаем пользователя
                if (b.getUser() != null) {
                    User fullUser = userRepository.findById(b.getUser().getId()).orElse(null);
                    b.setUser(fullUser);
                }
            })
            .collect(Collectors.toList());

    return ResponseEntity.ok(bookings);
}

    // ✅ Обновить статус бронирования
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateBookingStatus(@PathVariable Long id, @RequestParam String status) {
        return bookingRepository.findById(id)
                .map(booking -> {
                    booking.setStatus(status);
                    bookingRepository.save(booking);
                    return ResponseEntity.ok("Статус обновлён");
                })
                .orElse(ResponseEntity.status(404).body("Бронирование не найдено"));
    }

    // ✅ Удалить бронирование
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBooking(@PathVariable Long id) {
        if (!bookingRepository.existsById(id)) {
            return ResponseEntity.status(404).body("Бронирование не найдено");
        }
        bookingRepository.deleteById(id);
        return ResponseEntity.ok("Бронирование удалено");
    }
}
