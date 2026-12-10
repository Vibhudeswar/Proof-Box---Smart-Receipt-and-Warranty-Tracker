package com.proofbox.service;

import com.proofbox.dto.ReceiptClassificationDtos.ClassificationResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ReceiptClassificationService {

    private static final List<String> KNOWN_BRANDS = List.of(
        "Apple", "Samsung", "Sony", "LG", "Dell", "HP", "Lenovo", "Asus", "Acer", "MSI",
        "Microsoft", "Google", "OnePlus", "Xiaomi", "Redmi", "Realme", "Oppo", "Vivo", "Motorola", "Nothing",
        "Whirlpool", "Bosch", "Siemens", "IFB", "Haier", "Godrej", "Voltas", "Blue Star", "Daikin", "Hitachi",
        "Panasonic", "Philips", "Dyson", "Bajaj", "Havells", "Prestige", "Morphy Richards", "Crompton",
        "Bose", "JBL", "Sennheiser", "Boat", "Marshall", "Logitech", "Razer", "Corsair", "Keychron",
        "Canon", "Nikon", "Fujifilm", "GoPro", "DJI", "TP-Link", "Netgear", "SanDisk", "Western Digital",
        "Seagate", "Epson", "Brother", "IKEA", "Wakefit", "Godrej Interio", "Bosch Tools", "Makita", "DeWalt",
        "Black+Decker", "Stanley", "Michelin", "Exide", "Amaron"
    );

    private static final Set<String> RETAILER_WORDS = Set.of(
        "amazon", "flipkart", "best buy", "bestbuy", "walmart", "target", "croma", "reliance digital",
        "vijay sales", "tata cliq", "apple store", "invoice", "tax invoice", "receipt", "bill of supply",
        "gstin", "order summary", "shipping", "billing", "customer", "subtotal", "grand total", "total",
        "discount", "sgst", "cgst", "igst", "tax", "qty", "quantity", "price", "amount", "payment",
        "thank you", "sold by", "ship to", "bill to", "address", "phone", "email", "page"
    );

    private static final Map<String, List<String>> CATEGORY_KEYWORDS = new LinkedHashMap<>();
    static {
        CATEGORY_KEYWORDS.put("Computers & Laptops", List.of(
            "laptop", "macbook", "notebook", "thinkpad", "ideapad", "inspiron", "pavilion", "vivobook",
            "zenbook", "chromebook", "desktop", "pc", "imac", "mac mini", "monitor", "ssd", "nvme",
            "ram", "graphics card", "gpu", "motherboard", "keyboard", "mouse", "router", "printer", "scanner"
        ));
        CATEGORY_KEYWORDS.put("Mobile & Tablets", List.of(
            "iphone", "smartphone", "mobile", "phone", "galaxy s", "galaxy z", "galaxy a", "pixel",
            "ipad", "tablet", "redmi", "oneplus", "nord", "smartwatch", "apple watch", "galaxy watch"
        ));
        CATEGORY_KEYWORDS.put("Audio & Accessories", List.of(
            "headphone", "headphones", "earbuds", "earphone", "earphones", "airpods", "speaker",
            "soundbar", "subwoofer", "home theater", "microphone", "mic", "neckband", "charger", "power bank"
        ));
        CATEGORY_KEYWORDS.put("Home Appliances", List.of(
            "refrigerator", "fridge", "washing machine", "washer", "dryer", "air conditioner", "split ac",
            "window ac", "microwave", "oven", "dishwasher", "vacuum", "air purifier", "water purifier",
            "geyser", "heater", "mixer", "grinder", "blender", "kettle", "toaster", "iron", "fan",
            "chimney", "induction", "coffee maker", "television", "smart tv", "oled tv", "qled", "led tv"
        ));
        CATEGORY_KEYWORDS.put("Electronics", List.of(
            "camera", "dslr", "mirrorless", "lens", "projector", "playstation", "xbox", "nintendo",
            "console", "ups", "inverter", "hard drive", "pendrive", "sd card", "webcam", "gimbal", "drone"
        ));
        CATEGORY_KEYWORDS.put("Furniture", List.of(
            "chair", "ergonomic chair", "desk", "table", "sofa", "couch", "bed", "mattress",
            "wardrobe", "bookshelf", "cabinet", "recliner", "dining"
        ));
        CATEGORY_KEYWORDS.put("Tools & Hardware", List.of(
            "drill", "driver", "saw", "grinder", "wrench", "toolkit", "tool kit", "ladder",
            "pressure washer", "multimeter", "soldering"
        ));
        CATEGORY_KEYWORDS.put("Automotive", List.of(
            "tyre", "tire", "car battery", "dashcam", "dash cam", "helmet", "alloy", "car stereo",
            "air compressor", "wiper"
        ));
    }

    private static final Map<String, Integer> DEFAULT_WARRANTY_BY_CATEGORY = Map.of(
        "Home Appliances", 24,
        "Computers & Laptops", 12,
        "Mobile & Tablets", 12,
        "Audio & Accessories", 12,
        "Electronics", 12,
        "Furniture", 24,
        "Tools & Hardware", 12,
        "Automotive", 12,
        "Other", 12
    );

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("d-M-yyyy"),
        DateTimeFormatter.ofPattern("MM/dd/yyyy"),
        new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("dd MMM yyyy").toFormatter(Locale.ENGLISH),
        new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy").toFormatter(Locale.ENGLISH),
        new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("dd-MMM-yyyy").toFormatter(Locale.ENGLISH),
        new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("MMM dd, yyyy").toFormatter(Locale.ENGLISH),
        new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("MMM d, yyyy").toFormatter(Locale.ENGLISH),
        new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("dd MMMM yyyy").toFormatter(Locale.ENGLISH)
    );

    private static final Pattern DATE_PATTERN = Pattern.compile(
        "\\b(\\d{4}-\\d{2}-\\d{2}|\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{1,2}[\\s-][A-Za-z]{3,9}[\\s-]\\d{4}|[A-Za-z]{3,9}\\s+\\d{1,2},\\s*\\d{4})\\b"
    );

    private static final Pattern WARRANTY_PATTERN = Pattern.compile(
        "(?i)(?:warranty|guarantee|coverage|covered\\s+for|std\\.?\\s*warranty)?[^\\n]{0,30}?(\\d{1,3})\\s*(?:months?|mos?|mths?|years?|yrs?)\\s*(?:warranty|guarantee|manufacturer\\s+warranty)?"
    );

    private static final Pattern EXPLICIT_WARRANTY_PATTERN = Pattern.compile(
        "(?i)(?:warranty|guarantee|coverage)\\s*(?:period|duration|term|:|-|of|for)?\\s*[:\\-]?\\s*(\\d{1,3})\\s*(months?|mos?|mths?|years?|yrs?)"
            + "|(\\d{1,3})\\s*(months?|mos?|mths?|years?|yrs?)\\s*(?:manufacturer\\s+|limited\\s+|brand\\s+|onsite\\s+|official\\s+)?(?:warranty|guarantee)"
    );

    private static final Pattern PRICE_WITH_CURRENCY = Pattern.compile(
        "(?i)(?:₹|rs\\.?|inr|\\$|usd)\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)"
    );

    private static final Pattern PLAIN_AMOUNT = Pattern.compile(
        "([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{2})|[0-9]+\\.[0-9]{2})"
    );

    public ClassificationResponse classify(String rawText, String fileName) {
        String text = normalizeText(rawText);
        if (text.isBlank() && fileName != null && !fileName.isBlank()) {
            text = cleanFileNameAsHint(fileName);
        }

        List<String> lines = Arrays.stream(text.split("\\R"))
            .map(String::trim)
            .filter(s -> !s.isBlank())
            .toList();

        List<String> detectedFields = new ArrayList<>();

        String brand = detectBrand(text, fileName);
        if (!"Generic".equals(brand)) {
            detectedFields.add("brand");
        }

        String category = detectCategory(text, fileName);
        if (!"Other".equals(category)) {
            detectedFields.add("category");
        }

        String productName = detectProductName(lines, brand, category, fileName);
        if (!productName.isBlank()) {
            detectedFields.add("productName");
        }

        LocalDate purchaseDate = detectPurchaseDate(lines, text);
        if (purchaseDate != null) {
            detectedFields.add("purchaseDate");
        } else {
            purchaseDate = LocalDate.now();
        }

        Integer warrantyMonths = detectWarrantyMonths(text);
        if (warrantyMonths != null) {
            detectedFields.add("warrantyMonths");
        } else {
            warrantyMonths = DEFAULT_WARRANTY_BY_CATEGORY.getOrDefault(category, 12);
        }

        BigDecimal purchasePrice = detectPurchasePrice(lines, text);
        if (purchasePrice != null) {
            detectedFields.add("purchasePrice");
        } else {
            purchasePrice = BigDecimal.ZERO;
        }

        String confidence = detectedFields.size() >= 4
            ? "HIGH"
            : detectedFields.size() >= 2
                ? "MEDIUM"
                : "LOW";

        String preview = text.length() > 600 ? text.substring(0, 600) + "..." : text;

        return new ClassificationResponse(
            productName,
            brand,
            category,
            purchaseDate,
            warrantyMonths,
            purchasePrice,
            confidence,
            detectedFields,
            preview
        );
    }

    public String extractBasicPdfTextFallback(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return "";
        }
        String raw = new String(bytes, StandardCharsets.ISO_8859_1);
        StringBuilder sb = new StringBuilder();
        Pattern literalText = Pattern.compile("\\(([^()]{2,200})\\)\\s*(?:Tj|TJ)");
        Matcher m = literalText.matcher(raw);
        while (m.find()) {
            String segment = m.group(1)
                .replace("\\(", "(")
                .replace("\\)", ")")
                .replace("\\\\", "\\")
                .trim();
            if (isReadableAscii(segment)) {
                sb.append(segment).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private boolean isReadableAscii(String s) {
        if (s.isBlank()) return false;
        int printable = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 32 && c <= 126) printable++;
        }
        return printable >= s.length() * 0.85;
    }

    private String normalizeText(String rawText) {
        if (rawText == null) return "";
        return rawText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replaceAll("[\\t ]+", " ")
            .trim();
    }

    private String cleanFileNameAsHint(String fileName) {
        String base = fileName.replaceFirst("\\.[^.]+$", "");
        return base.replaceAll("[_\\-]+", " ").trim();
    }

    private String detectBrand(String text, String fileName) {
        String combined = (text + " " + (fileName != null ? cleanFileNameAsHint(fileName) : ""))
            .toLowerCase(Locale.ROOT);

        for (String brand : KNOWN_BRANDS) {
            Pattern p = Pattern.compile("\\b" + Pattern.quote(brand.toLowerCase(Locale.ROOT)) + "\\b");
            if (p.matcher(combined).find()) {
                return brand;
            }
        }

        // Check explicit "Brand: X" label
        Matcher labelMatcher = Pattern.compile("(?im)^\\s*brand\\s*[:\\-]\\s*([A-Za-z0-9+&.\\- ]{2,30})$")
            .matcher(text);
        if (labelMatcher.find()) {
            return capitalizeWords(labelMatcher.group(1).trim());
        }

        return "Generic";
    }

    private String detectCategory(String text, String fileName) {
        String combined = (text + " " + (fileName != null ? cleanFileNameAsHint(fileName) : ""))
            .toLowerCase(Locale.ROOT);

        String bestCategory = "Other";
        int bestScore = 0;

        for (Map.Entry<String, List<String>> entry : CATEGORY_KEYWORDS.entrySet()) {
            int score = 0;
            for (String kw : entry.getValue()) {
                Pattern p = Pattern.compile("\\b" + Pattern.quote(kw) + "\\b");
                if (p.matcher(combined).find()) {
                    score += kw.contains(" ") ? 2 : 1;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestCategory = entry.getKey();
            }
        }

        // Fallback brand-to-category inference
        if ("Other".equals(bestCategory)) {
            if (combined.contains("apple") || combined.contains("dell") || combined.contains("lenovo")
                || combined.contains("hp") || combined.contains("asus") || combined.contains("acer")) {
                return "Computers & Laptops";
            }
            if (combined.contains("whirlpool") || combined.contains("ifb") || combined.contains("voltas")
                || combined.contains("daikin") || combined.contains("haier") || combined.contains("dyson")) {
                return "Home Appliances";
            }
            if (combined.contains("bose") || combined.contains("jbl") || combined.contains("sennheiser")) {
                return "Audio & Accessories";
            }
            if (combined.contains("samsung") || combined.contains("sony") || combined.contains("lg")
                || combined.contains("philips")) {
                return "Electronics";
            }
        }

        return bestCategory;
    }

    private String detectProductName(List<String> lines, String brand, String category, String fileName) {
        // 1. Explicit label like "Product:" / "Item:" / "Model:"
        for (String line : lines) {
            Matcher m = Pattern.compile("(?i)^(?:product(?:\\s+name)?|item(?:\\s+description)?|model|description)\\s*[:\\-]\\s*(.+)$")
                .matcher(line);
            if (m.find()) {
                String candidate = cleanProductLine(m.group(1));
                if (candidate.length() >= 3) {
                    return truncate(candidate, 120);
                }
            }
        }

        // 2. Score lines that look like product descriptions (contain brand or category keyword and aren't headers/totals)
        String bestLine = null;
        int bestScore = Integer.MIN_VALUE;

        for (String line : lines) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (line.length() < 4 || line.length() > 140) continue;
            if (isNonProductLine(lower)) continue;

            int score = 0;
            if (!"Generic".equals(brand) && lower.contains(brand.toLowerCase(Locale.ROOT))) {
                score += 4;
            }
            for (List<String> kws : CATEGORY_KEYWORDS.values()) {
                for (String kw : kws) {
                    if (lower.contains(kw)) {
                        score += 3;
                        break;
                    }
                }
            }
            // Item lines often contain model numbers (letters + digits)
            if (Pattern.compile("\\b[A-Za-z]{1,5}\\d{1,5}[A-Za-z0-9-]*\\b").matcher(line).find()) {
                score += 2;
            }
            // Penalize lines that are mostly numbers or addresses
            if (lower.matches(".*\\b(street|road|avenue|pin|zip|state|india|usa|gst|pan|cin)\\b.*")) {
                score -= 5;
            }
            if (score > bestScore && score > 0) {
                bestScore = score;
                bestLine = cleanProductLine(line);
            }
        }

        if (bestLine != null && bestLine.length() >= 3) {
            return truncate(bestLine, 120);
        }

        // 3. Fallback from fileName or brand+category
        if (fileName != null && !fileName.isBlank()) {
            String hint = cleanFileNameAsHint(fileName);
            if (hint.length() >= 3 && !hint.toLowerCase(Locale.ROOT).matches("^(receipt|invoice|img|scan|document|photo).*")) {
                return truncate(capitalizeWords(hint), 120);
            }
        }

        if (!"Generic".equals(brand) && !"Other".equals(category)) {
            return brand + " " + singularCategory(category);
        }

        return "";
    }

    private boolean isNonProductLine(String lower) {
        if (lower.matches("^[0-9.,₹$€£\\s:/-]+$")) return true;
        for (String word : RETAILER_WORDS) {
            if (lower.startsWith(word) || lower.contains("gstin") || lower.contains("invoice no")
                || lower.contains("order id") || lower.contains("grand total") || lower.contains("sub total")
                || lower.contains("subtotal") || lower.contains("amount paid") || lower.contains("taxable")) {
                return true;
            }
        }
        return false;
    }

    private String cleanProductLine(String line) {
        String cleaned = line
            .replaceAll("(?i)\\bqty\\s*[:\\-]?\\s*\\d+\\b", "")
            .replaceAll("(?:₹|rs\\.?|inr|\\$)\\s*[0-9,]+(?:\\.[0-9]{1,2})?", "")
            .replaceAll("\\s+[0-9,]+\\.[0-9]{2}\\s*$", "")
            .replaceAll("^\\d+[.)\\s]+", "")
            .replaceAll("\\s{2,}", " ")
            .trim();
        return cleaned;
    }

    private LocalDate detectPurchaseDate(List<String> lines, String fullText) {
        // Priority 1: lines mentioning purchase/invoice/order date
        for (String line : lines) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.contains("date") && !lower.contains("expiry") && !lower.contains("valid")) {
                LocalDate parsed = findFirstDate(line);
                if (parsed != null) return parsed;
            }
        }
        // Priority 2: any valid date in text (not far in the future)
        return findFirstDate(fullText);
    }

    private LocalDate findFirstDate(String text) {
        Matcher m = DATE_PATTERN.matcher(text);
        LocalDate maxReasonable = LocalDate.now().plusDays(1);
        while (m.find()) {
            String token = m.group(1).trim();
            LocalDate parsed = tryParseDate(token);
            if (parsed != null && parsed.getYear() >= 2000 && !parsed.isAfter(maxReasonable)) {
                return parsed;
            }
        }
        return null;
    }

    private LocalDate tryParseDate(String token) {
        String normalized = token.replaceAll("\\s+", " ").trim();
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(normalized, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        // Handle 2-digit year like dd/MM/yy
        if (normalized.matches("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2}")) {
            String sep = normalized.contains("/") ? "/" : "-";
            String[] parts = normalized.split("[/-]");
            try {
                int d = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]);
                int y = 2000 + Integer.parseInt(parts[2]);
                return LocalDate.of(y, m, d);
            } catch (Exception ignored) {
                // ignore invalid date
            }
            try {
                return LocalDate.parse(normalized, DateTimeFormatter.ofPattern("d" + sep + "M" + sep + "yy"));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Integer detectWarrantyMonths(String text) {
        Matcher explicit = EXPLICIT_WARRANTY_PATTERN.matcher(text);
        if (explicit.find()) {
            String numStr = explicit.group(1) != null ? explicit.group(1) : explicit.group(3);
            String unitStr = explicit.group(2) != null ? explicit.group(2) : explicit.group(4);
            int value = Integer.parseInt(numStr);
            if (unitStr.toLowerCase(Locale.ROOT).startsWith("y")) {
                value *= 12;
            }
            if (value >= 1 && value <= 240) {
                return value;
            }
        }

        // Secondary check for lines explicitly mentioning warranty
        for (String line : text.split("\\R")) {
            if (line.toLowerCase(Locale.ROOT).contains("warranty") || line.toLowerCase(Locale.ROOT).contains("guarantee")) {
                Matcher m = WARRANTY_PATTERN.matcher(line);
                if (m.find() && m.group(1) != null) {
                    int value = Integer.parseInt(m.group(1));
                    if (line.toLowerCase(Locale.ROOT).matches(".*\\b\\d+\\s*(?:years?|yrs?)\\b.*")) {
                        value *= 12;
                    }
                    if (value >= 1 && value <= 240) {
                        return value;
                    }
                }
            }
        }

        return null;
    }

    private BigDecimal detectPurchasePrice(List<String> lines, String fullText) {
        // Priority 1: Grand Total / Total Amount / Net Payable / Amount Paid
        List<String> totalKeywords = List.of(
            "grand total", "total amount", "net payable", "amount paid", "invoice total", "net amount", "total payable", "total"
        );
        for (String kw : totalKeywords) {
            for (int i = lines.size() - 1; i >= 0; i--) {
                String line = lines.get(i);
                String lower = line.toLowerCase(Locale.ROOT);
                if (lower.contains(kw) && !lower.contains("subtotal") && !lower.contains("sub total") && !lower.contains("total qty")) {
                    BigDecimal amt = extractAmountFromLine(line);
                    if (amt != null && amt.compareTo(BigDecimal.ZERO) > 0) {
                        return amt;
                    }
                }
            }
        }

        // Priority 2: Largest currency-prefixed amount in receipt
        BigDecimal maxCurrencyAmount = null;
        Matcher m = PRICE_WITH_CURRENCY.matcher(fullText);
        while (m.find()) {
            BigDecimal val = parseDecimal(m.group(1));
            if (val != null && (maxCurrencyAmount == null || val.compareTo(maxCurrencyAmount) > 0)) {
                maxCurrencyAmount = val;
            }
        }
        return maxCurrencyAmount;
    }

    private BigDecimal extractAmountFromLine(String line) {
        Matcher currencyMatcher = PRICE_WITH_CURRENCY.matcher(line);
        BigDecimal lastFound = null;
        while (currencyMatcher.find()) {
            lastFound = parseDecimal(currencyMatcher.group(1));
        }
        if (lastFound != null) return lastFound;

        Matcher plainMatcher = PLAIN_AMOUNT.matcher(line);
        while (plainMatcher.find()) {
            lastFound = parseDecimal(plainMatcher.group(1));
        }
        return lastFound;
    }

    private BigDecimal parseDecimal(String raw) {
        try {
            return new BigDecimal(raw.replace(",", "").trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String singularCategory(String category) {
        return switch (category) {
            case "Computers & Laptops" -> "Computer";
            case "Mobile & Tablets" -> "Device";
            case "Home Appliances" -> "Appliance";
            case "Audio & Accessories" -> "Audio Device";
            case "Tools & Hardware" -> "Tool";
            default -> "Product";
        };
    }

    private String capitalizeWords(String input) {
        String[] parts = input.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)))
              .append(part.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    private String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen).trim();
    }
}
