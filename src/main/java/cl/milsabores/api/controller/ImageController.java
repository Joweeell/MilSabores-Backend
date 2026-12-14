package cl.milsabores.api.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import java.nio.file.*;
import java.util.Map;
import java.util.UUID;
import java.io.IOException;

@RestController
@RequestMapping("/api")
public class ImageController {

    private final Path directory;

    public ImageController(
        @Value("${app.upload.directory:uploads/products}") String directory
    ) throws IOException {
        this.directory = Paths.get(directory)
            .toAbsolutePath().normalize();

        Files.createDirectories(this.directory);
    }

    @PostMapping(
        value = "/admin/images",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public Map<String, String> upload(
        @RequestParam("file") MultipartFile file
    ) throws IOException {

        if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La imagen debe pesar menos de 5 MB."
            );
        }

        try (var input = file.getInputStream();
             ImageInputStream stream = ImageIO.createImageInputStream(input)) {

            if (stream == null) {
                throw invalidImage();
            }

            var readers = ImageIO.getImageReaders(stream);

            if (!readers.hasNext()) {
                throw invalidImage();
            }

            var reader = readers.next();

            try {
                reader.setInput(stream, true, true);

                String format = reader.getFormatName().toLowerCase(
                    java.util.Locale.ROOT
                );

                if (!format.equals("jpeg") &&
                    !format.equals("jpg") &&
                    !format.equals("png")) {
                    throw invalidImage();
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width < 1 || height < 1 ||
                    width > 4096 || height > 4096) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La imagen supera las dimensiones permitidas."
                    );
                }

                var image = reader.read(0);

                String extension = format.equals("png") ? "png" : "jpg";
                String name = UUID.randomUUID() + "." + extension;

                Path destination = directory.resolve(name);

                if (!ImageIO.write(image, extension, destination.toFile())) {
                    throw invalidImage();
                }

                return Map.of("url", "/api/images/" + name);

            } finally {
                reader.dispose();
            }
        }
    }

    @GetMapping("/images/{name}")
    public ResponseEntity<Resource> image(@PathVariable String name) {

        if (!name.matches("[a-f0-9-]{36}\\.(jpg|png)")) {
            return ResponseEntity.notFound().build();
        }

        Path path = directory.resolve(name).normalize();

        if (!path.startsWith(directory) ||
            !Files.isRegularFile(path)) {
            return ResponseEntity.notFound().build();
        }

        MediaType type = name.endsWith(".png")
            ? MediaType.IMAGE_PNG
            : MediaType.IMAGE_JPEG;

        return ResponseEntity.ok()
            .contentType(type)
            .header("X-Content-Type-Options", "nosniff")
            .body(new FileSystemResource(path));
    }

    private ResponseStatusException invalidImage() {
        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Solo se permiten imagenes JPG y PNG validas."
        );
    }
}
