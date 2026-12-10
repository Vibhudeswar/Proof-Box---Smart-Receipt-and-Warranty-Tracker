package com.proofbox;

import com.proofbox.config.AppExceptions;
import com.proofbox.config.JwtService;
import com.proofbox.dto.AuthDtos;
import com.proofbox.dto.ProductDtos;
import com.proofbox.dto.ServiceHistoryDtos;
import com.proofbox.entity.Notification;
import com.proofbox.entity.Product;
import com.proofbox.entity.User;
import com.proofbox.entity.WarrantyStatus;
import com.proofbox.repository.*;
import com.proofbox.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProofBoxServiceUnitTest {

    @Mock private UserRepository userRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ReceiptRepository receiptRepository;
    @Mock private ServiceHistoryRepository serviceHistoryRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private AuthenticationManager authenticationManager;

    @TempDir
    Path tempDir;

    @Test
    void registerHashesPasswordAndRejectsDuplicateEmail() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        JwtService jwtService = new JwtService("ProofBoxTestJwtSecretKeyThatIsLongEnoughForHmacSha256!", 3600000);
        AuthService authService = new AuthService(userRepository, encoder, jwtService, authenticationManager);

        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        AuthDtos.AuthResponse response = authService.register(
            new AuthDtos.RegisterRequest("Alice", "Alice@Example.com", "secret123")
        );

        assertEquals("alice@example.com", response.user().email());
        assertNotNull(response.token());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertTrue(encoder.matches("secret123", userCaptor.getValue().getPassword()));

        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);
        assertThrows(AppExceptions.ConflictException.class, () ->
            authService.register(new AuthDtos.RegisterRequest("Alice", "alice@example.com", "secret123"))
        );
    }

    @Test
    void productCreationCalculatesExpiryAndTriggersReminderWithoutDuplicates() {
        NotificationService notificationService = new NotificationService(notificationRepository, productRepository);
        ReceiptService receiptService = new ReceiptService(receiptRepository, productRepository, tempDir.toString());
        ServiceHistoryService historyService = new ServiceHistoryService(serviceHistoryRepository, productRepository);
        ProductService productService = new ProductService(
            productRepository,
            receiptRepository,
            serviceHistoryRepository,
            receiptService,
            historyService,
            notificationService
        );

        User owner = new User("Alice", "alice@example.com", "hash");
        owner.setId(10L);

        LocalDate purchaseDate = LocalDate.now().minusMonths(12).plusDays(7);
        ProductDtos.ProductRequest request = new ProductDtos.ProductRequest(
            "MacBook Pro",
            "Electronics",
            "Apple",
            purchaseDate,
            12,
            new BigDecimal("1999.00")
        );

        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(42L);
            return p;
        });
        when(notificationRepository.existsByProductIdAndReminderDays(42L, 7)).thenReturn(false);
        when(receiptRepository.countByProductId(42L)).thenReturn(0L);

        ProductDtos.ProductResponse created = productService.createProduct(request, owner);

        assertEquals(purchaseDate.plusMonths(12), created.expiryDate());
        assertEquals(WarrantyStatus.EXPIRING_SOON, created.warrantyStatus());

        ArgumentCaptor<Notification> notifCaptor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(1)).save(notifCaptor.capture());
        assertEquals(7, notifCaptor.getValue().getReminderDays());
    }

    @Test
    void receiptUploadValidatesFileTypeAndEnforcesOwnership() {
        ReceiptService receiptService = new ReceiptService(receiptRepository, productRepository, tempDir.toString());
        User alice = new User("Alice", "alice@example.com", "hash");
        alice.setId(1L);

        Product product = new Product();
        product.setId(5L);
        product.setUser(alice);

        when(productRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(product));
        when(receiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        MockMultipartFile validPdf = new MockMultipartFile(
            "file",
            "receipt.pdf",
            "application/pdf",
            "\uFEFF %PDF-1.4\n...".getBytes(StandardCharsets.UTF_8)
        );
        var saved = receiptService.uploadReceipt(5L, validPdf, alice);
        assertEquals("receipt.pdf", saved.fileName());
        assertEquals("application/pdf", saved.contentType());

        MockMultipartFile validJpeg = new MockMultipartFile(
            "file",
            "photo.jpeg",
            "image/pjpeg",
            new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10}
        );
        var savedJpeg = receiptService.uploadReceipt(5L, validJpeg, alice);
        assertEquals("image/jpeg", savedJpeg.contentType());

        MockMultipartFile validWebp = new MockMultipartFile(
            "file",
            "scan.webp",
            "image/webp",
            new byte[]{'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P'}
        );
        var savedWebp = receiptService.uploadReceipt(5L, validWebp, alice);
        assertEquals("image/webp", savedWebp.contentType());

        MockMultipartFile invalidExe = new MockMultipartFile(
            "file",
            "malware.exe",
            "application/octet-stream",
            "MZ...".getBytes(StandardCharsets.US_ASCII)
        );
        assertThrows(AppExceptions.BadRequestException.class, () ->
            receiptService.uploadReceipt(5L, invalidExe, alice)
        );

        User bob = new User("Bob", "bob@example.com", "hash");
        bob.setId(2L);
        when(productRepository.findByIdAndUserId(5L, 2L)).thenReturn(Optional.empty());
        assertThrows(AppExceptions.ResourceNotFoundException.class, () ->
            receiptService.getReceiptsForProduct(5L, bob)
        );
    }

    @Test
    void serviceHistoryEnforcesOwnershipAndCreatesRecords() {
        ServiceHistoryService serviceHistoryService = new ServiceHistoryService(
            serviceHistoryRepository,
            productRepository
        );
        User alice = new User("Alice", "alice@example.com", "hash");
        alice.setId(1L);
        Product product = new Product();
        product.setId(8L);
        product.setProductName("OLED TV");
        product.setBrand("LG");
        product.setUser(alice);

        when(productRepository.findByIdAndUserId(8L, 1L)).thenReturn(Optional.of(product));
        when(serviceHistoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var res = serviceHistoryService.addServiceRecord(
            8L,
            new ServiceHistoryDtos.ServiceHistoryRequest(
                LocalDate.now(),
                "Replaced power board",
                new BigDecimal("120.00")
            ),
            alice
        );
        assertEquals("OLED TV", res.productName());
        assertEquals(new BigDecimal("120.00"), res.serviceCost());

        when(serviceHistoryRepository.findByProductUserIdOrderByServiceDateDescIdDesc(1L))
            .thenReturn(List.of());
        assertTrue(serviceHistoryService.getAllUserServiceHistory(alice).isEmpty());
    }
}
