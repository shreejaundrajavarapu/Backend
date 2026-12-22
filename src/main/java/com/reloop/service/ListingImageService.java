package com.reloop.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.reloop.entity.ListingImage;
import com.reloop.entity.MaterialListing;
import com.reloop.repository.ListingImageRepository;
import com.reloop.repository.MaterialListingRepository;
import com.reloop.security.CurrentUserService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class ListingImageService {

    private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Pattern STORED_FILE_NAME =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)");

    private final ListingImageRepository listingImageRepository;
    private final MaterialListingRepository materialListingRepository;
    private final CurrentUserService currentUserService;
    private final Path uploadDirectory;

    public ListingImageService(
            ListingImageRepository listingImageRepository,
            MaterialListingRepository materialListingRepository,
            CurrentUserService currentUserService,
            @Value("${app.upload-dir:${user.home}/reloop-uploads}") String uploadDirectory) {
        this.listingImageRepository = listingImageRepository;
        this.materialListingRepository = materialListingRepository;
        this.currentUserService = currentUserService;
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @Transactional
    public List<String> uploadImages(Long listingId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("Select at least one image to upload");
        }

        MaterialListing listing = materialListingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Listing not found"));
        Long currentUserId = currentUserService.getCurrentUser().getId();
        if (!listing.getSupplier().getUser().getId().equals(currentUserId)) {
            throw new AccessDeniedException("You can only upload images to your own listings");
        }

        List<ValidatedImage> validatedImages = files.stream()
                .map(this::validateImage)
                .toList();
        List<Path> storedFiles = new ArrayList<>();

        try {
            Files.createDirectories(uploadDirectory);
            List<ListingImage> records = new ArrayList<>();
            for (ValidatedImage validated : validatedImages) {
                String fileName = UUID.randomUUID() + "." + validated.extension();
                Path destination = uploadDirectory.resolve(fileName).normalize();
                if (!destination.startsWith(uploadDirectory)) {
                    throw new IllegalStateException("Invalid image storage path");
                }

                validated.file().transferTo(destination);
                storedFiles.add(destination);

                ListingImage image = new ListingImage();
                image.setMaterialListing(listing);
                image.setFileUrl("/api/listing-images/" + fileName);
                records.add(image);
            }

            return listingImageRepository.saveAll(records).stream()
                    .map(ListingImage::getFileUrl)
                    .toList();
        } catch (IOException exception) {
            removeStoredFiles(storedFiles);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store uploaded images",
                    exception);
        } catch (RuntimeException exception) {
            removeStoredFiles(storedFiles);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public Path getImagePath(String fileName) {
        if (fileName == null || !STORED_FILE_NAME.matcher(fileName).matches()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found");
        }

        String fileUrl = "/api/listing-images/" + fileName;
        listingImageRepository.findByFileUrl(fileUrl)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Image not found"));

        Path imagePath = uploadDirectory.resolve(fileName).normalize();
        if (!imagePath.startsWith(uploadDirectory) || !Files.isRegularFile(imagePath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found");
        }
        return imagePath;
    }

    private ValidatedImage validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded image is empty");
        }
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException("Each image must be 5 MB or smaller");
        }

        String contentType = file.getContentType();
        String extension = switch (contentType == null ? "" : contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg", "image/jpg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> throw new IllegalArgumentException(
                    "Unsupported image type. Allowed formats: JPEG, PNG, and WebP");
        };

        try {
            byte[] header = file.getBytes();
            if (!hasValidSignature(header, extension)) {
                throw new IllegalArgumentException(
                        "Image content does not match its declared file type");
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Unable to read uploaded image", exception);
        }
        return new ValidatedImage(file, extension);
    }

    private boolean hasValidSignature(byte[] bytes, String extension) {
        return switch (extension) {
            case "jpg" -> bytes.length >= 3
                    && (bytes[0] & 0xff) == 0xff
                    && (bytes[1] & 0xff) == 0xd8
                    && (bytes[2] & 0xff) == 0xff;
            case "png" -> bytes.length >= 8
                    && (bytes[0] & 0xff) == 0x89
                    && bytes[1] == 0x50
                    && bytes[2] == 0x4e
                    && bytes[3] == 0x47
                    && bytes[4] == 0x0d
                    && bytes[5] == 0x0a
                    && bytes[6] == 0x1a
                    && bytes[7] == 0x0a;
            case "webp" -> bytes.length >= 12
                    && bytes[0] == 'R'
                    && bytes[1] == 'I'
                    && bytes[2] == 'F'
                    && bytes[3] == 'F'
                    && bytes[8] == 'W'
                    && bytes[9] == 'E'
                    && bytes[10] == 'B'
                    && bytes[11] == 'P';
            default -> false;
        };
    }

    private void removeStoredFiles(List<Path> storedFiles) {
        for (Path storedFile : storedFiles) {
            try {
                Files.deleteIfExists(storedFile);
            } catch (IOException exception) {
                log.warn("Unable to remove incomplete image upload at {}", storedFile, exception);
            }
        }
    }

    private record ValidatedImage(MultipartFile file, String extension) {}
}
