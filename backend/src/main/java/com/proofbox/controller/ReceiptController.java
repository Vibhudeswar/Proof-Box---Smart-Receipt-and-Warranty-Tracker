package com.proofbox.controller;

import com.proofbox.dto.ReceiptClassificationDtos;
import com.proofbox.dto.ReceiptDtos;
import com.proofbox.entity.User;
import com.proofbox.service.AuthService;
import com.proofbox.service.ReceiptClassificationService;
import com.proofbox.service.ReceiptService;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ReceiptController {

    private final ReceiptService receiptService;
    private final ReceiptClassificationService classificationService;
    private final AuthService authService;

    public ReceiptController(
        ReceiptService receiptService,
        ReceiptClassificationService classificationService,
        AuthService authService
    ) {
        this.receiptService = receiptService;
        this.classificationService = classificationService;
        this.authService = authService;
    }

    @PostMapping(value = "/receipts/classify", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ReceiptClassificationDtos.ClassificationResponse> classifyReceiptText(
        @RequestBody ReceiptClassificationDtos.ClassifyRequest request
    ) {
        return ResponseEntity.ok(
            classificationService.classify(request.text(), request.fileName())
        );
    }

    @PostMapping(value = "/receipts/classify-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ReceiptClassificationDtos.ClassificationResponse> classifyReceiptFile(
        @RequestParam("file") MultipartFile file,
        @RequestParam(value = "text", required = false) String extractedText
    ) throws IOException {
        String text = extractedText != null && !extractedText.isBlank()
            ? extractedText
            : classificationService.extractBasicPdfTextFallback(file.getBytes());
        return ResponseEntity.ok(
            classificationService.classify(text, file.getOriginalFilename())
        );
    }

    @PostMapping(value = "/products/{productId}/receipts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ReceiptDtos.ReceiptResponse> uploadReceipt(
        Authentication authentication,
        @PathVariable Long productId,
        @RequestParam("file") MultipartFile file
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(receiptService.uploadReceipt(productId, file, user));
    }

    @GetMapping("/products/{productId}/receipts")
    public ResponseEntity<List<ReceiptDtos.ReceiptResponse>> listReceipts(
        Authentication authentication,
        @PathVariable Long productId
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(receiptService.getReceiptsForProduct(productId, user));
    }

    @GetMapping("/receipts/{receiptId}/view")
    public ResponseEntity<Resource> viewReceipt(
        Authentication authentication,
        @PathVariable Long receiptId
    ) {
        return serveReceipt(authentication, receiptId, ContentDisposition.inline());
    }

    @GetMapping("/receipts/{receiptId}/download")
    public ResponseEntity<Resource> downloadReceipt(
        Authentication authentication,
        @PathVariable Long receiptId
    ) {
        return serveReceipt(authentication, receiptId, ContentDisposition.attachment());
    }

    @DeleteMapping("/receipts/{receiptId}")
    public ResponseEntity<Void> deleteReceipt(
        Authentication authentication,
        @PathVariable Long receiptId
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        receiptService.deleteReceipt(receiptId, user);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Resource> serveReceipt(
        Authentication authentication,
        Long receiptId,
        ContentDisposition.Builder dispositionBuilder
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        ReceiptService.LoadedReceipt loaded = receiptService.loadReceiptFile(receiptId, user);

        ContentDisposition disposition = dispositionBuilder
            .filename(loaded.receipt().getFileName(), StandardCharsets.UTF_8)
            .build();

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(loaded.receipt().getContentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .header("X-Content-Type-Options", "nosniff")
            .body(loaded.resource());
    }
}
