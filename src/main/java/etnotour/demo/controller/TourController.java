package etnotour.demo.controller;

import etnotour.demo.model.Tour;
import etnotour.demo.repository.TourRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RestController
@RequestMapping("/api/tours")
@CrossOrigin(origins = "*")
public class TourController {

    private final TourRepository tourRepository;

    public TourController(TourRepository tourRepository) {
        this.tourRepository = tourRepository;
    }

    // ============================
    // 1️⃣ Получить все туры
    // ============================
    @GetMapping
    public List<Tour> getAllTours() {
        return tourRepository.findAll();
    }

    // ============================
    // 2️⃣ Получить тур по ID
    // ============================
    @GetMapping("/{id}")
    public ResponseEntity<Tour> getTour(@PathVariable Long id) {
        return tourRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ============================
    // 3️⃣ Создать тур
    // ============================
    @PostMapping
    public ResponseEntity<Tour> createTour(@RequestBody Tour tour) {
        Tour saved = tourRepository.save(tour);
        return ResponseEntity.ok(saved);
    }

    // ============================
    // 4️⃣ Обновить тур
    // ============================
    @PutMapping("/{id}")
    public ResponseEntity<Tour> updateTour(@PathVariable Long id, @RequestBody Tour updatedTour) {
        return tourRepository.findById(id)
                .map(existing -> {
                    existing.setTitle(updatedTour.getTitle());
                    existing.setDescription(updatedTour.getDescription());
                    existing.setPrice(updatedTour.getPrice());
                    existing.setDestination(updatedTour.getDestination());
                    existing.setStartDate(updatedTour.getStartDate());
                    existing.setEndDate(updatedTour.getEndDate());
                    existing.setImageUrls(updatedTour.getImageUrls());
                    return ResponseEntity.ok(tourRepository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // ============================
    // 5️⃣ Удалить тур
    // ============================
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTour(@PathVariable Long id) {
        if (!tourRepository.existsById(id)) return ResponseEntity.notFound().build();
        tourRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ============================
    // 6️⃣ Загрузить фото
    // ============================
    @PostMapping("/{id}/upload")
    public ResponseEntity<Map<String, String>> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file
    ) throws IOException {

        Optional<Tour> opt = tourRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Tour tour = opt.get();

        // Папка для изображений
        String folder = "uploads/";
        Files.createDirectories(Paths.get(folder));

        // Имя файла
        String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path path = Paths.get(folder + filename);

        // Сохранение файла
        Files.write(path, file.getBytes());

        // URL для клиента
        String fileUrl = "/api/tours/image/" + filename;

        // Добавляем URL в список
        List<String> urls = tour.getImageUrls();
        if (urls == null) urls = new ArrayList<>();
        urls.add(fileUrl);

        tour.setImageUrls(urls);
        tourRepository.save(tour);

        Map<String, String> response = new HashMap<>();
        response.put("url", fileUrl);

        return ResponseEntity.ok(response);
    }

    // ============================
    // 7️⃣ Отдаём картинку клиенту
    // ============================
    @GetMapping("/image/{filename}")
    public ResponseEntity<byte[]> getImage(@PathVariable String filename) throws IOException {
        Path imgPath = Paths.get("uploads/" + filename);

        if (!Files.exists(imgPath)) return ResponseEntity.notFound().build();

        byte[] image = Files.readAllBytes(imgPath);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE)
                .body(image);
    }
@DeleteMapping("/{id}/photos")
public ResponseEntity<?> deleteAllPhotos(@PathVariable Long id) {
    Tour tour = tourRepository.findById(id).orElse(null);
    if (tour == null) return ResponseEntity.notFound().build();

    tour.getImageUrls().clear();
    tourRepository.save(tour);

    return ResponseEntity.ok().build();
}
}
