package com.proofbox.service;

import com.proofbox.config.AppExceptions;
import com.proofbox.dto.ReceiptDtos;
import com.proofbox.entity.Product;
import com.proofbox.entity.Receipt;
import com.proofbox.entity.User;
import com.proofbox.repository.ProductRepository;
import com.proofbox.repository.ReceiptRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class ReceiptService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;
    private static final Map<String, String> ALLOWED_TYPES = Map.ofEntries(
        Map.entry("application/pdf", "pdf"),
        Map.entry("application/x-pdf", "pdf"),
        Map.entry("image/jpeg", "jpg"),
        Map.entry("image/jpg", "jpg"),
        Map.entry("image/pjpeg", "jpg"),
        Map.entry("image/png", "png"),
        Map.entry("image/x-png", "png"),
        Map.entry("image/webp", "webp")
    );

    private final ReceiptRepository receiptRepository;
    private final ProductRepository productRepository;
    private final Path uploadRoot;

    public ReceiptService(
        ReceiptRepository receiptRepository,
        ProductRepository productRepository,
        @Value("${app.storage.upload-dir}") String uploadDir
    ) {
        this.receiptRepository = receiptRepository;
        this.productRepository = productRepository;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize receipt storage directory", ex);
        }
    }

    @Transactional
    public ReceiptDtos.ReceiptResponse uploadReceipt(Long productId, MultipartFile file, User user) {
        Product product = productRepository.findByIdAndUserId(productId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Product not found"));

        if (file == null || file.isEmpty()) {
            throw new AppExceptions.BadRequestException("Please select a receipt file to upload");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new AppExceptions.BadRequestException("Receipt file exceeds the 10 MB size limit");
        }

        String rawContentType = file.getContentType() != null
            ? file.getContentType().toLowerCase(Locale.ROOT).trim()
            : "";
        String originalFilename = StringUtils.cleanPath(
            file.getOriginalFilename() != null ? file.getOriginalFilename() : "receipt"
        );

        String resolvedType = resolveAndValidateFileType(rawContentType, originalFilename, file);
        String extension = ALLOWED_TYPES.get(resolvedType);
        String storedFilename = UUID.randomUUID() + "." + extension;
        Path targetPath = uploadRoot.resolve(storedFilename).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new AppExceptions.BadRequestException("Invalid storage path");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store receipt file", ex);
        }

        Receipt receipt = new Receipt();
        receipt.setProduct(product);
        receipt.setFileName(sanitizeOriginalName(originalFilename, extension));
        receipt.setFilePath(storedFilename);
        receipt.setContentType(normalizeStoredContentType(resolvedType));
        receipt.setFileSize(file.getSize());

        Receipt saved = receiptRepository.save(receipt);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ReceiptDtos.ReceiptResponse> getReceiptsForProduct(Long productId, User user) {
        productRepository.findByIdAndUserId(productId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Product not found"));
        return receiptRepository.findByProductIdOrderByUploadedAtDesc(productId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public LoadedReceipt loadReceiptFile(Long receiptId, User user) {
        Receipt receipt = receiptRepository.findByIdAndProductUserId(receiptId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Receipt not found"));

        Path filePath = uploadRoot.resolve(receipt.getFilePath()).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
            throw new AppExceptions.ResourceNotFoundException("Stored receipt file could not be found");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new AppExceptions.ResourceNotFoundException("Stored receipt file is not readable");
            }
            return new LoadedReceipt(receipt, resource);
        } catch (MalformedURLException ex) {
            throw new AppExceptions.ResourceNotFoundException("Invalid receipt file path");
        }
    }

    @Transactional
    public void deleteReceipt(Long receiptId, User user) {
        Receipt receipt = receiptRepository.findByIdAndProductUserId(receiptId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Receipt not found"));

        deletePhysicalFileQuietly(receipt.getFilePath());
        receiptRepository.delete(receipt);
    }

    public void deletePhysicalFilesForProduct(Product product) {
        for (Receipt receipt : product.getReceipts()) {
            deletePhysicalFileQuietly(receipt.getFilePath());
        }
    }

    private void deletePhysicalFileQuietly(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Path filePath = uploadRoot.resolve(relativePath).normalize();
            if (filePath.startsWith(uploadRoot)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
            // Avoid failing transaction if physical file is already gone
        }
    }

    private String resolveAndValidateFileType(String rawContentType, String filename, MultipartFile file) {
        String detectedFromBytes = detectContentTypeFromMagicBytes(file);
        if (detectedFromBytes != null) {
            return detectedFromBytes;
        }

        String cleanContentType = rawContentType.contains(";")
            ? rawContentType.substring(0, rawContentType.indexOf(';')).trim()
            : rawContentType;
        String lowerName = filename.toLowerCase(Locale.ROOT);
        boolean hasAllowedHint = ALLOWED_TYPES.containsKey(cleanContentType)
            || lowerName.endsWith(".pdf")
            || lowerName.endsWith(".jpg")
            || lowerName.endsWith(".jpeg")
            || lowerName.endsWith(".jfif")
            || lowerName.endsWith(".png")
            || lowerName.endsWith(".webp");

        if (!hasAllowedHint) {
            throw new AppExceptions.BadRequestException(
                "Unsupported file format. Please upload a PDF, JPG, JPEG, PNG, or WEBP receipt."
            );
        }

        throw new AppExceptions.BadRequestException(
            "File contents do not match a valid PDF, JPG, JPEG, PNG, or WEBP receipt."
        );
    }

    private String normalizeStoredContentType(String resolvedType) {
        return switch (resolvedType) {
            case "image/jpg", "image/pjpeg" -> "image/jpeg";
            case "image/x-png" -> "image/png";
            case "application/x-pdf" -> "application/pdf";
            default -> resolvedType;
        };
    }

    private String detectContentTypeFromMagicBytes(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = is.readNBytes(1024);
            if (header.length < 4) {
                return null;
            }
            // JPEG: FF D8 FF
            if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
                return "image/jpeg";
            }
            // PNG: 89 50 4E 47
            if (header.length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 'P'
                && header[2] == 'N'
                && header[3] == 'G') {
                return "image/png";
            }
            // WEBP: RIFF....WEBP
            if (header.length >= 12
                && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
                return "image/webp";
            }
            // PDF: %PDF anywhere within first 1024 bytes (handles UTF-8 BOM or leading whitespace)
            for (int i = 0; i <= header.length - 4; i++) {
                if (header[i] == '%' && header[i + 1] == 'P' && header[i + 2] == 'D' && header[i + 3] == 'F') {
                    return "application/pdf";
                }
            }
            return null;
        } catch (IOException ex) {
            return null;
        }
    }

    private String sanitizeOriginalName(String originalName, String extension) {
        String base = Paths.get(originalName).getFileName().toString().replaceAll("[\\r\\n\"\\\\/]", "_").trim();
        if (base.isEmpty()) {
            return "receipt." + extension;
        }
        return base.length() > 255 ? base.substring(0, 255) : base;
    }

    public ReceiptDtos.ReceiptResponse toResponse(Receipt receipt) {
        return new ReceiptDtos.ReceiptResponse(
            receipt.getId(),
            receipt.getProduct().getId(),
            receipt.getFileName(),
            receipt.getContentType(),
            receipt.getFileSize(),
            receipt.getUploadedAt()
        );
    }

    public record LoadedReceipt(Receipt receipt, Resource resource) {
    }
}
