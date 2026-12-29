package com.example.enterprise.interfaces.rest;

import com.example.enterprise.application.port.ProductService;
import com.example.enterprise.domain.Product;
import com.example.enterprise.infrastructure.feature.RequiresFeature;
import com.example.enterprise.interfaces.rest.dto.BulkResultResponse;
import com.example.enterprise.interfaces.rest.dto.CursorPageResponse;
import com.example.enterprise.interfaces.rest.dto.ProductBulkDeleteRequest;
import com.example.enterprise.interfaces.rest.dto.ProductBulkRequest;
import com.example.enterprise.interfaces.rest.dto.ProductBulkUpdateRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
import com.example.enterprise.interfaces.rest.dto.PageResponse;
import com.example.enterprise.interfaces.rest.dto.ProductResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.example.enterprise.domain.port.CursorPageResult;
import com.example.enterprise.domain.port.PageResult;
import com.example.enterprise.domain.port.ProductFilter;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@Tag(name = "Products", description = "Product management operations")
@RequestMapping({"/api/products", "/api/v1/products"})
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @Operation(summary = "Create product", description = "Creates a new product. Requires ADMIN role.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Product created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input"),
            @ApiResponse(responseCode = "409", description = "Duplicate product name")
    })
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        Product product = productService.createProduct(
                request.name(),
                request.price(),
                request.stock()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ProductResponse.fromDomain(product));
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasRole('ADMIN')")
    @RequiresFeature("bulk-import")
    public ResponseEntity<List<ProductResponse>> createProductsBulk(
            @Valid @RequestBody ProductBulkRequest request) {
        List<ProductService.CreateCommand> commands = request.items().stream()
                .map(r -> new ProductService.CreateCommand(r.name(), r.price(), r.stock()))
                .toList();
        List<Product> products = productService.createProductsBulk(commands);
        List<ProductResponse> responses = products.stream()
                .map(ProductResponse::fromDomain)
                .toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(responses);
    }


    @GetMapping(value = "/export", produces = "text/csv")
    public void exportProducts(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"products-" + Instant.now().getEpochSecond() + ".csv\"");

        List<Product> products = productService.getAllProducts();

        try (CSVPrinter printer = new CSVPrinter(
                new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8),
                CSVFormat.DEFAULT.withHeader("id", "name", "price", "stock"))) {
            for (Product p : products) {
                printer.printRecord(p.id(), p.name(), p.price(), p.stock());
            }
        }
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> importProducts(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }

        List<ProductService.CreateCommand> commands = new ArrayList<>();
        List<Map<String, Object>> errors = new ArrayList<>();
        int rowNum = 2;

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT
                     .withFirstRecordAsHeader()
                     .withTrim()
                     .withIgnoreEmptyLines()
                     .parse(reader)) {

            if (!parser.getHeaderMap().containsKey("name")
                    || !parser.getHeaderMap().containsKey("price")
                    || !parser.getHeaderMap().containsKey("stock")) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "CSV must contain headers: name, price, stock"
                ));
            }

            for (CSVRecord record : parser) {
                try {
                    String name = record.get("name");
                    double price = Double.parseDouble(record.get("price"));
                    int stock = Integer.parseInt(record.get("stock"));
                    if (name == null || name.isBlank()) {
                        throw new IllegalArgumentException("name cannot be blank");
                    }
                    if (price <= 0) {
                        throw new IllegalArgumentException("price must be > 0");
                    }
                    if (stock < 0) {
                        throw new IllegalArgumentException("stock must be >= 0");
                    }
                    commands.add(new ProductService.CreateCommand(name, price, stock));
                } catch (Exception e) {
                    errors.add(Map.of("row", rowNum, "error", e.getMessage()));
                }
                rowNum++;
            }
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid CSV: " + e.getMessage()));
        }

        if (!errors.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "created", 0,
                    "errors", errors
            ));
        }

        if (commands.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No data rows found"));
        }

        try {
            List<Product> created = productService.createProductsBulk(commands);
            List<ProductResponse> responses = created.stream()
                    .map(ProductResponse::fromDomain)
                    .toList();
            return ResponseEntity.ok(Map.of(
                    "created", created.size(),
                    "products", responses
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }


    @PatchMapping("/bulk")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BulkResultResponse<ProductResponse>> bulkUpdate(
            @Valid @RequestBody ProductBulkUpdateRequest request) {
        List<ProductService.BulkUpdateItem> items = request.updates().stream()
                .map(u -> new ProductService.BulkUpdateItem(u.id(), u.name(), u.price(), u.stock()))
                .toList();
        List<BulkResultResponse.ItemResult<ProductResponse>> results = productService.bulkUpdate(items).stream()
                .map(r -> new BulkResultResponse.ItemResult<>(
                        r.id().toString(), r.success(),
                        r.product() != null ? ProductResponse.fromDomain(r.product()) : null,
                        r.error()))
                .toList();
        return ResponseEntity.ok(BulkResultResponse.from(results));
    }

    @DeleteMapping("/bulk")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BulkResultResponse<Void>> bulkDelete(
            @Valid @RequestBody ProductBulkDeleteRequest request) {
        List<BulkResultResponse.ItemResult<Void>> results = productService.bulkDelete(request.ids()).stream()
                .map(r -> new BulkResultResponse.ItemResult<Void>(
                        r.id().toString(), r.success(), null, r.error()))
                .toList();
        return ResponseEntity.ok(BulkResultResponse.from(results));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody ProductRequest request) {
        Product product = productService.updateProduct(
                id,
                request.name(),
                request.price(),
                request.stock()
        );
        return ResponseEntity.ok(ProductResponse.fromDomain(product));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID", description = "Returns a single product. Requires authentication.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<ProductResponse> getProduct(
            @Parameter(description = "Product UUID") @PathVariable UUID id) {
        Product product = productService.getProductById(id);
        return ResponseEntity.ok(ProductResponse.fromDomain(product));
    }

    @GetMapping
    @Operation(summary = "List products (paged)", description = "Returns paginated list of non-deleted products.")
    public ResponseEntity<PageResponse<ProductResponse>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") String direction) {
        PageResult<Product> pageResult = productService.getAllProducts(page, size, sortBy, direction);
        PageResponse<ProductResponse> response = PageResponse.fromResult(pageResult, ProductResponse::fromDomain);
        return ResponseEntity.ok(response);
    }



    @GetMapping("/cursor")
    @Operation(summary = "Cursor-based pagination", description = "Scalable pagination with opaque cursor. Recommended for large datasets.")
    public ResponseEntity<CursorPageResponse<ProductResponse>> getProductsCursor(
            @Parameter(description = "Opaque cursor from previous page's nextCursor field")
            @RequestParam(required = false) String cursor,
            @Parameter(description = "Page size (1-100)")
            @RequestParam(defaultValue = "20") int size) {
        CursorPageResult<Product> result = productService.getProductsCursor(cursor, size);
        return ResponseEntity.ok(CursorPageResponse.from(result, ProductResponse::fromDomain));
    }

    @GetMapping("/filter")
    @RequiresFeature("advanced-filter")
    public ResponseEntity<PageResponse<ProductResponse>> filterProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Integer minStock,
            @RequestParam(required = false) Integer maxStock,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") String direction) {

        ProductFilter filter = new ProductFilter(name, minPrice, maxPrice, minStock, maxStock);
        PageResult<Product> pageResult = productService.filterProducts(filter, page, size, sortBy, direction);
        PageResponse<ProductResponse> response = PageResponse.fromResult(pageResult, ProductResponse::fromDomain);
        return ResponseEntity.ok(response);
    }


    @GetMapping("/search/fts")
    @Operation(summary = "Full-text search", description = "PostgreSQL tsvector full-text search ranked by relevance. PostgreSQL only.")
    public ResponseEntity<List<ProductResponse>> fulltextSearch(
            @Parameter(description = "Search query text")
            @RequestParam String q,
            @Parameter(description = "Max results (1-100)")
            @RequestParam(defaultValue = "20") int limit) {
        List<ProductResponse> results = productService.fulltextSearch(q, limit).stream()
                .map(ProductResponse::fromDomain)
                .toList();
        return ResponseEntity.ok(results);
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by name", description = "Case-insensitive partial match.")
    public ResponseEntity<List<ProductResponse>> searchProducts(
            @Parameter(description = "Search substring") @RequestParam String name) {
        List<ProductResponse> responses = productService.searchProducts(name)
                .stream()
                .map(ProductResponse::fromDomain)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> countProducts() {
        return ResponseEntity.ok(Map.of("count", productService.countProducts()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete product (soft)", description = "Soft-deletes a product. Product can be restored. Requires ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product deleted"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductResponse> restoreProduct(@PathVariable UUID id) {
        Product product = productService.restoreProduct(id);
        return ResponseEntity.ok(ProductResponse.fromDomain(product));
    }

    @PatchMapping("/{id}/stock")
    public ResponseEntity<ProductResponse> adjustStock(
            @PathVariable UUID id,
            @RequestParam int delta) {
        Product product = productService.adjustStock(id, delta);
        return ResponseEntity.ok(ProductResponse.fromDomain(product));
    }
}
