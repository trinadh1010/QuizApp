package com.trinadh.quizapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Stores verification documents on disk, outside the web root.
 *
 * - Only PDF, PNG and JPG files up to 5 MB are accepted, and the file content (not just the name) must match.
 * - Files are saved under a random name; the name sent by the browser is never used as a path.
 * - Files can only be read back through the SuperAdmin endpoint.
 */
@Service
public class FileStorageService {

    public static final long MAX_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "pdf", "application/pdf",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg");

    public record StoredFile(String storedName, String originalName, String contentType, long size) {
    }

    private final Path root;

    public FileStorageService(@Value("${app.storage.dir:uploads}") String directory) {
        this.root = Paths.get(directory).toAbsolutePath().normalize().resolve("verification");
    }

    /** Checks the file and writes it to disk. Throws 400 when the file is not acceptable. */
    public StoredFile store(MultipartFile file, String label) {
        String extension = validate(file, label);
        String storedName = UUID.randomUUID() + "." + extension;

        try {
            Files.createDirectories(root);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, resolve(storedName));
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the uploaded file");
        }

        return new StoredFile(storedName, displayName(file), CONTENT_TYPES.get(extension), file.getSize());
    }

    /** Validates a file without saving it. Returns the lower-case extension. */
    public String validate(MultipartFile file, String label) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " is larger than 5 MB");
        }

        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = name.lastIndexOf('.');
        String extension = dot >= 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!CONTENT_TYPES.containsKey(extension)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " must be a PDF, PNG or JPG file");
        }

        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(8);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " could not be read");
        }
        if (!matchesSignature(extension, head)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    label + " does not look like a real " + extension.toUpperCase(Locale.ROOT) + " file");
        }
        return extension;
    }

    private boolean matchesSignature(String extension, byte[] head) {
        switch (extension) {
            case "pdf":
                return startsWith(head, 0x25, 0x50, 0x44, 0x46, 0x2D);                       // %PDF-
            case "png":
                return startsWith(head, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);   // PNG signature
            default:
                return startsWith(head, 0xFF, 0xD8, 0xFF);                                   // JPEG
        }
    }

    private boolean startsWith(byte[] head, int... expected) {
        if (head.length < expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((head[i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    /** Safe name for display only. */
    private String displayName(MultipartFile file) {
        String name = StringUtils.cleanPath(file.getOriginalFilename() == null ? "document" : file.getOriginalFilename());
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[^A-Za-z0-9._ -]", "_");
        return name.length() > 120 ? name.substring(name.length() - 120) : name;
    }

    /** Location of a stored file. Refuses anything outside the storage folder. */
    public Path resolve(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if (!path.startsWith(root)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
        }
        return path;
    }

    public void deleteQuietly(String storedName) {
        try {
            Files.deleteIfExists(resolve(storedName));
        } catch (IOException | RuntimeException e) {
            // best effort clean-up
        }
    }
}
