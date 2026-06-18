package rs.ac.uns.ftn.sitapp.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp");

    private final Path profilePicturesDir;

    public FileStorageService(@Value("${sitapp.upload.profile-pictures-dir}") String profilePicturesDir) {
        this.profilePicturesDir = Path.of(profilePicturesDir);
    }

    public String storeProfilePicture(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profilna slika je obavezna");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profilna slika mora biti JPEG, PNG ili WebP");
        }

        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };

        String filename = UUID.randomUUID() + extension;

        try {
            Files.createDirectories(profilePicturesDir);
            Path target = profilePicturesDir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return filename;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Čuvanje profilne slike nije uspelo");
        }
    }

    public Path resolveProfilePicture(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Neispravno ime fajla");
        }

        Path file = profilePicturesDir.resolve(filename).normalize();
        if (!file.startsWith(profilePicturesDir.normalize()) || !Files.exists(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Profilna slika nije pronađena");
        }

        return file;
    }

}
