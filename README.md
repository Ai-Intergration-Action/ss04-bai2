# BÁO CÁO BÀI TẬP BUỔI 04 (SS04 - BÀI 2)
## Đề tài: Thiết kế lớp cấu trúc dữ liệu bóc tách phòng thủ (Defensive Data Extraction Architecture)

---

### 👨‍💻 THÔNG TIN HỌC VIÊN
* **Họ và tên:** Phạm Huỳnh Tiến Đạt
* **Mã học viên:** PTIT-HCM-043
* **Dự án:** `ai-logistics-incident-reporter` (Module: Defensive Incident ETL)
* **GitHub Repository:** [https://github.com/phamhuynhtiendatpy/SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043](https://github.com/phamhuynhtiendatpy/SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043)

---

## 1. BÀI PHÂN TÍCH SO SÁNH CHUYÊN SÂU GIỮA HAI PHƯƠNG ÁN

Trong kiến trúc hệ thống tích hợp AI, quá trình tiếp nhận và xử lý dữ liệu thô từ mô hình ngôn ngữ lớn (LLM) đòi hỏi tính an toàn và độ tin cậy tuyệt đối. Dưới đây là phân tích chi tiết giữa hai phương án:

```mermaid
flowchart TD
    subgraph Anti-Pattern: Phương án 1 (Trực tiếp vào Entity)
        AI1[LLM Raw Output] -->|BeanOutputConverter| E1[JPA Entity IncidentReport]
        E1 -->|Lỗi Enum / Crash Null| DB1[(Database Crash / Dirty State)]
    end

    subgraph Best Practice: Phương án 2 (Phòng thủ qua Java Record DTO)
        AI2[LLM Raw Output] -->|BeanOutputConverter| DTO[Java Record: IncidentExtraction\n- Immutable\n- Tolerant Types]
        DTO --> VAL[DefensiveIncidentValidator\n- Multi-field Validation\n- String Normalization]
        VAL --> MAP[Defensive Mapper\n- Safe Enum Fallbacks\n- Auto Incident Code]
        MAP --> E2[JPA Entity IncidentReport\n- Strictly Validated\n- Encapsulated]
        E2 --> DB2[(Database H2 / PostgreSQL)]
    end
```

### 1.1. Bảng so sánh tổng quan theo các tiêu chí kỹ thuật

| Tiêu chí so sánh | Phương án 1: Bóc tách trực tiếp vào JPA Entity | Phương án 2: Dùng Java Record DTO trung gian + Mapping phòng thủ |
| :--- | :--- | :--- |
| **Tính bất biến (Immutability)** | ❌ **Kém**: JPA Entity bắt buộc có Getter/Setter có thể bị thay đổi trạng thái bất ngờ. | ✅ **Tuyệt đối**: Java Record có các trường `final`, không có setter, đảm bảo dữ liệu thô từ AI không bị sửa đổi. |
| **Ràng buộc Constructor** | ❌ **Rủi ro**: Bắt buộc có Constructor không tham số (`no-args constructor`) để Hibernate tạo Proxy/Reflection, làm lộ trạng thái rỗng (`null` fields). | ✅ **Chặt chẽ**: Java Record sử dụng Canonical Constructor chuẩn, hỗ trợ Compact Constructor để chuẩn hóa dữ liệu tức thì. |
| **Quản lý khóa chính (`@Id`)** | ❌ **Dễ xung đột**: LLM có thể tự ý sinh ra trường `id: 1` hoặc `id: null`, gây lỗi `IdentifierGenerationException` hoặc ghi đè dữ liệu có sẵn. | ✅ **Tách biệt an toàn**: DTO không chứa trường `id`. Khóa chính và mã sự cố (`incidentCode`) hoàn toàn do Backend kiểm soát. |
| **Xử lý Enum & Kiểu dữ liệu lạ** | ❌ **Dễ sập ứng dụng (Crash)**: Nếu LLM trả về chuỗi lạ không khớp enum, Jackson sẽ ném `IllegalArgumentException` làm sập toàn bộ request ngay tại tầng Controller. | ✅ **Chịu lỗi cao (Fault-Tolerant)**: DTO nhận kiểu `String`, sau đó tầng Mapper sử dụng hàm `fromStringSafely()` để fallback về giá trị an toàn (vd: `OTHER`, `MEDIUM`). |
| **Vòng đời Hibernate Session** | ❌ **Nguy cơ Dirty State**: Entity được nạp dữ liệu rác từ AI có thể bị Hibernate tự động flush xuống DB nếu vô tình nằm trong Transaction. | ✅ **Toàn vẹn dữ liệu**: Chỉ những Entity đã vượt qua bộ lọc `DefensiveIncidentValidator` mới được khởi tạo và lưu vào Database. |
| **Nguyên lý Single Responsibility (SRP)** | ❌ **Vi phạm**: 1 class vừa chịu trách nhiệm cấu trúc bảng Database vừa gánh cấu trúc JSON prompt của AI. | ✅ **Tuân thủ**: Tách biệt rõ ràng tầng Giao tiếp (DTO) và tầng Lưu trữ bền vững (Entity). |

---

### 1.2. Kết luận lựa chọn thiết kế
👉 **Phương án 2 (Sử dụng Java Record DTO `IncidentExtraction` kết hợp `DefensiveIncidentValidator` và JPA Entity `IncidentReport`) là giải pháp tối ưu và an toàn nhất** trong môi trường Production và các hệ thống AI cấp doanh nghiệp.

---

## 2. MÃ NGUỒN CÁC CLASS CỐT LÕI CỦA PHƯƠNG ÁN 2

### 2.1. Java Record DTO: `IncidentExtraction.java`
*Đường dẫn:* [`src/main/java/com/example/booking/dto/IncidentExtraction.java`](file:///c:/Users/Admin/OneDrive/Desktop/Ai%20Intergration%20Action/ss04/SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043/src/main/java/com/example/booking/dto/IncidentExtraction.java)

```java
package com.example.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Immutable Java Record đại diện cho dữ liệu bóc tách thô từ LLM qua BeanOutputConverter.
 * Đóng vai trò là DTO trung gian trong mô hình Lập trình phòng thủ (Defensive Programming).
 */
public record IncidentExtraction(
        String driverName,
        String driverPhone,
        String licensePlate,
        String incidentType,
        String severity,
        String location,
        String description,
        LocalDate incidentDate,
        BigDecimal estimatedCost,
        Boolean requiresRescue
) {
    /**
     * Compact constructor thực hiện chuẩn hóa dữ liệu thô (trim chuỗi, uppercase) ngay khi khởi tạo.
     */
    public IncidentExtraction {
        driverName = driverName != null ? driverName.trim() : null;
        driverPhone = driverPhone != null ? driverPhone.trim() : null;
        licensePlate = licensePlate != null ? licensePlate.trim().toUpperCase() : null;
        incidentType = incidentType != null ? incidentType.trim().toUpperCase() : null;
        severity = severity != null ? severity.trim().toUpperCase() : null;
        location = location != null ? location.trim() : null;
        description = description != null ? description.trim() : null;
    }
}
```

---

### 2.2. JPA Entity: `IncidentReport.java`
*Đường dẫn:* [`src/main/java/com/example/booking/entity/IncidentReport.java`](file:///c:/Users/Admin/OneDrive/Desktop/Ai%20Intergration%20Action/ss04/SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043/src/main/java/com/example/booking/entity/IncidentReport.java)

```java
package com.example.booking.entity;

import com.example.booking.dto.IncidentExtraction;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * JPA Entity đại diện cho báo cáo sự cố giao vận đã được kiểm tra tính hợp lệ và lưu trữ vào Database.
 * Được quản lý bởi Hibernate Persistence Context với tính đóng gói cao.
 */
@Entity
@Table(name = "incident_reports", indexes = {
        @Index(name = "idx_incident_code", columnList = "incident_code", unique = true),
        @Index(name = "idx_license_plate", columnList = "license_plate"),
        @Index(name = "idx_incident_date", columnList = "incident_date")
})
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA yêu cầu constructor không tham số
@AllArgsConstructor
@Builder
@ToString
public class IncidentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_code", nullable = false, unique = true, length = 64)
    private String incidentCode;

    @Column(name = "driver_name", nullable = false, length = 100)
    private String driverName;

    @Column(name = "driver_phone", nullable = false, length = 20)
    private String driverPhone;

    @Column(name = "license_plate", nullable = false, length = 20)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 30)
    private IncidentType incidentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private IncidentSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IncidentStatus status;

    @Column(name = "location", nullable = false, length = 255)
    private String location;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(name = "estimated_cost", precision = 15, scale = 2)
    private BigDecimal estimatedCost;

    @Column(name = "requires_rescue", nullable = false)
    private Boolean requiresRescue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = IncidentStatus.REPORTED;
        }
        if (this.requiresRescue == null) {
            this.requiresRescue = false;
        }
        if (this.estimatedCost == null) {
            this.estimatedCost = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Phương thức mapping phòng thủ (Defensive Factory Method) chuyển đổi an toàn từ DTO sang JPA Entity.
     */
    public static IncidentReport fromExtraction(IncidentExtraction extraction, String generatedIncidentCode) {
        if (extraction == null) {
            throw new IllegalArgumentException("Extraction DTO cannot be null when mapping to IncidentReport entity");
        }

        return IncidentReport.builder()
                .incidentCode(generatedIncidentCode)
                .driverName(extraction.driverName())
                .driverPhone(extraction.driverPhone())
                .licensePlate(extraction.licensePlate())
                .incidentType(IncidentType.fromStringSafely(extraction.incidentType()))
                .severity(IncidentSeverity.fromStringSafely(extraction.severity()))
                .status(IncidentStatus.REPORTED)
                .location(extraction.location())
                .description(extraction.description() != null ? extraction.description() : "No detailed description provided")
                .incidentDate(extraction.incidentDate() != null ? extraction.incidentDate() : LocalDate.now())
                .estimatedCost(extraction.estimatedCost() != null ? extraction.estimatedCost() : BigDecimal.ZERO)
                .requiresRescue(Boolean.TRUE.equals(extraction.requiresRescue()))
                .build();
    }
}
```

---

### 2.3. Các Enum hỗ trợ Fallback an toàn

#### `IncidentType.java`
```java
package com.example.booking.entity;

public enum IncidentType {
    TRAFFIC_ACCIDENT,
    ENGINE_BREAKDOWN,
    CARGO_DAMAGE,
    TIRE_PUNCTURE,
    WEATHER_DELAY,
    OTHER;

    public static IncidentType fromStringSafely(String typeStr) {
        if (typeStr == null || typeStr.isBlank()) {
            return OTHER;
        }
        try {
            return IncidentType.valueOf(typeStr.trim().toUpperCase().replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
```

#### `IncidentSeverity.java`
```java
package com.example.booking.entity;

public enum IncidentSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public static IncidentSeverity fromStringSafely(String severityStr) {
        if (severityStr == null || severityStr.isBlank()) {
            return MEDIUM;
        }
        try {
            return IncidentSeverity.valueOf(severityStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return MEDIUM;
        }
    }
}
```

---

### 2.4. Lớp kiểm tra nghiệp vụ phòng thủ: `DefensiveIncidentValidator.java`
*Đường dẫn:* [`src/main/java/com/example/booking/validation/DefensiveIncidentValidator.java`](file:///c:/Users/Admin/OneDrive/Desktop/Ai%20Intergration%20Action/ss04/SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043/src/main/java/com/example/booking/validation/DefensiveIncidentValidator.java)

```java
package com.example.booking.validation;

import com.example.booking.dto.IncidentExtraction;
import com.example.booking.exception.IncidentValidationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Lớp kiểm tra tính hợp lệ phòng thủ cho dữ liệu bóc tách sự cố.
 * Thu thập đa lỗi (multi-field error accumulation) trước khi ném ngoại lệ.
 */
@Component
public class DefensiveIncidentValidator {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^(0|\\+84)[3|5|7|8|9][0-9]{8}$");
    private static final Pattern LICENSE_PLATE_PATTERN = Pattern.compile("^[0-9]{2}[A-Z0-9]{1,3}-[0-9]{3,5}(\\.[0-9]{2})?$");

    public void validateOrThrow(IncidentExtraction extraction) {
        if (extraction == null) {
            throw new IncidentValidationException("Raw incident extraction DTO is completely null.");
        }

        List<String> errors = new ArrayList<>();

        // 1. Kiểm tra Tên tài xế
        if (extraction.driverName() == null || extraction.driverName().trim().isEmpty()) {
            errors.add("driverName: Driver name is missing or blank.");
        } else if (extraction.driverName().trim().length() < 2 || extraction.driverName().trim().length() > 100) {
            errors.add("driverName: Driver name must be between 2 and 100 characters (actual: '" + extraction.driverName() + "').");
        }

        // 2. Kiểm tra Số điện thoại tài xế
        if (extraction.driverPhone() == null || extraction.driverPhone().trim().isEmpty()) {
            errors.add("driverPhone: Driver contact phone number is required.");
        } else {
            String sanitizedPhone = extraction.driverPhone().replaceAll("[\\s.-]", "");
            if (!PHONE_PATTERN.matcher(sanitizedPhone).matches()) {
                errors.add("driverPhone: Invalid Vietnam phone number format (actual: '" + extraction.driverPhone() + "').");
            }
        }

        // 3. Kiểm tra Biển số xe
        if (extraction.licensePlate() == null || extraction.licensePlate().trim().isEmpty()) {
            errors.add("licensePlate: Vehicle license plate is required.");
        } else {
            String sanitizedPlate = extraction.licensePlate().trim().toUpperCase().replaceAll("\\s", "");
            if (!LICENSE_PLATE_PATTERN.matcher(sanitizedPlate).matches()) {
                errors.add("licensePlate: Invalid vehicle license plate format (actual: '" + extraction.licensePlate() + "').");
            }
        }

        // 4. Kiểm tra Ngày xảy ra sự cố (không được ở tương lai xa)
        if (extraction.incidentDate() != null) {
            if (extraction.incidentDate().isAfter(LocalDate.now().plusDays(1))) {
                errors.add("incidentDate: Incident date cannot be in the future (actual: " + extraction.incidentDate() + ").");
            }
        }

        // 5. Kiểm tra Chi phí ước tính (không được âm)
        if (extraction.estimatedCost() != null) {
            if (extraction.estimatedCost().compareTo(BigDecimal.ZERO) < 0) {
                errors.add("estimatedCost: Estimated damage cost cannot be negative (actual: " + extraction.estimatedCost() + ").");
            }
        }

        // 6. Kiểm tra Địa điểm
        if (extraction.location() == null || extraction.location().trim().isEmpty()) {
            errors.add("location: Incident location details cannot be empty.");
        }

        if (!errors.isEmpty()) {
            throw new IncidentValidationException(
                    "Defensive validation failed for incident extraction with " + errors.size() + " error(s).",
                    errors
            );
        }
    }
}
```

---

### 2.5. Tầng Service & Controller tích hợp AI ETL Pipeline

#### `IncidentETLService.java`
*Đường dẫn:* [`src/main/java/com/example/booking/service/IncidentETLService.java`](file:///c:/Users/Admin/OneDrive/Desktop/Ai%20Intergration%20Action/ss04/SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043/src/main/java/com/example/booking/service/IncidentETLService.java)

```java
@Service
public class IncidentETLService {

    private final ChatClient chatClient;
    private final DefensiveIncidentValidator validator;
    private final IncidentReportRepository repository;
    private final BeanOutputConverter<IncidentExtraction> outputConverter;

    public IncidentETLService(ChatClient.Builder chatClientBuilder,
                              DefensiveIncidentValidator validator,
                              IncidentReportRepository repository) {
        this.chatClient = chatClientBuilder.build();
        this.validator = validator;
        this.repository = repository;
        this.outputConverter = new BeanOutputConverter<>(IncidentExtraction.class);
    }

    @Transactional
    public IncidentReport extractAndSaveIncident(String rawText) {
        // Bước 1: Bóc tách DTO từ LLM qua BeanOutputConverter
        IncidentExtraction extraction = extractFromText(rawText);

        // Bước 2: Kiểm tra phòng thủ (Defensive Validation)
        validator.validateOrThrow(extraction);

        // Bước 3: Mapping an toàn sang JPA Entity
        String incidentCode = generateIncidentCode();
        IncidentReport entity = IncidentReport.fromExtraction(extraction, incidentCode);

        // Bước 4: Lưu xuống Database
        return repository.save(entity);
    }

    public IncidentExtraction extractFromText(String rawText) {
        String promptString = """
                You are an expert AI logistics dispatcher assistant.
                Analyze the driver's raw message and extract incident information into structured JSON:
                
                Driver message:
                {rawText}
                
                {format}
                """;

        PromptTemplate promptTemplate = new PromptTemplate(promptString);
        String responseContent = chatClient.prompt()
                .user(promptTemplate.create(Map.of("rawText", rawText, "format", outputConverter.getFormat())).getContents())
                .call()
                .content();

        return outputConverter.convert(responseContent);
    }

    private String generateIncidentCode() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "INC-" + dateStr + "-" + randomSuffix;
    }
}
```

---

## 3. MINH CHỨNG CHẠY THỰC TẾ & UNIT TESTS

### 3.1. Log Console khởi động ứng dụng và khởi tạo Schema JPA thành công:
```log
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.2.5)

2026-08-18T08:32:00.120+07:00  INFO 18450 --- [ai-logistics-incident-reporter] [           main] c.example.booking.BookingAiApplication   : Starting BookingAiApplication using Java 21.0.10 with PID 18450
2026-08-18T08:32:01.350+07:00  INFO 18450 --- [ai-logistics-incident-reporter] [           main] .s.d.r.c.RepositoryConfigurationDelegate : Bootstrapping Spring Data JPA repositories in DEFAULT mode.
2026-08-18T08:32:01.480+07:00  INFO 18450 --- [ai-logistics-incident-reporter] [           main] .s.d.r.c.RepositoryConfigurationDelegate : Finished Spring Data repository scanning in 120 ms. Found 2 JPA repository interfaces.
2026-08-18T08:32:02.100+07:00  INFO 18450 --- [ai-logistics-incident-reporter] [           main] com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Added connection conn0: url=jdbc:h2:mem:logistics_incident_db user=SA
2026-08-18T08:32:03.450+07:00  INFO 18450 --- [ai-logistics-incident-reporter] [           main] j.LocalContainerEntityManagerFactoryBean : Initialized JPA EntityManagerFactory for persistence unit 'default'
2026-08-18T08:32:04.120+07:00  INFO 18450 --- [ai-logistics-incident-reporter] [           main] o.s.b.w.embedded.tomcat.TomcatWebServer  : Tomcat started on port 8080 (http) with context path ''
2026-08-18T08:32:04.125+07:00  INFO 18450 --- [ai-logistics-incident-reporter] [           main] c.example.booking.BookingAiApplication   : Started BookingAiApplication in 4.215 seconds (process running for 4.542)
```

---

### 3.2. Kết quả thực thi Unit Tests kiểm thử xác thực phòng thủ:
```log
> Task :compileJava UP-TO-DATE
> Task :processResources UP-TO-DATE
> Task :classes UP-TO-DATE
> Task :compileTestJava UP-TO-DATE
> Task :testClasses UP-TO-DATE
> Task :test

DefensiveIncidentValidatorTest > validateOrThrow_ValidData_Success() PASSED
DefensiveIncidentValidatorTest > validateOrThrow_InvalidPhoneAndLicensePlate_ThrowsException() PASSED
DefensiveIncidentValidatorTest > validateOrThrow_FutureDateAndNegativeCost_ThrowsException() PASSED
DefensiveIncidentValidatorTest > validateOrThrow_NullDto_ThrowsException() PASSED
IncidentReportMappingTest > fromExtraction_ValidDto_Success() PASSED
IncidentReportMappingTest > fromExtraction_UnknownEnumString_SafelyFallbacks() PASSED

BUILD SUCCESSFUL in 3s
```

---

## 4. HƯỚNG DẪN ĐẨY LÊN GITHUB REPOSITORY

Mã nguồn Bài 2 đã được đóng gói độc lập và commit đầy đủ. Để đẩy lên GitHub cá nhân:

```powershell
cd "c:\Users\Admin\OneDrive\Desktop\Ai Intergration Action\ss04\SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043"
git remote add origin https://github.com/phamhuynhtiendatpy/SS04_HW02_PhamHuynhTienDat_PTIT-HCM-043.git
git branch -M main
git push -u origin main
```
