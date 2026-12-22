package com.reloop.controller;

import java.nio.file.Path;
import java.util.List;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.reloop.dto.ApiDtos.ListingImagesResponse;
import com.reloop.service.ListingImageService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class ListingImageController {

    private final ListingImageService listingImageService;

    @PreAuthorize("hasRole('SUPPLIER')")
    @PostMapping(
            path = "/api/listings/{listingId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ListingImagesResponse> uploadListingImages(
            @PathVariable Long listingId,
            @RequestPart("files") List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ListingImagesResponse(
                        listingImageService.uploadImages(listingId, files)));
    }

    @GetMapping("/api/listing-images/{fileName}")
    public ResponseEntity<Resource> getListingImage(@PathVariable String fileName) {
        Path imagePath = listingImageService.getImagePath(fileName);
        Resource resource = new FileSystemResource(imagePath);
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1);
        MediaType contentType = switch (extension) {
            case "jpg" -> MediaType.IMAGE_JPEG;
            case "png" -> MediaType.IMAGE_PNG;
            case "webp" -> MediaType.parseMediaType("image/webp");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
        if (!resource.exists() || !resource.isReadable()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found");
        }

        return ResponseEntity.ok()
                .contentType(contentType)
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noCache())
                .body(resource);
    }
}
