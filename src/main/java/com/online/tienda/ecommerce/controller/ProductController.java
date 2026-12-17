package com.online.tienda.ecommerce.controller;


import com.online.tienda.ecommerce.dto.ProductRequestDto;
import com.online.tienda.ecommerce.dto.ProductResponseDto;
import com.online.tienda.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.converters.models.PageableAsQueryParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Set;

@RestController
@RequestMapping("api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "name", "price", "stock");

    @GetMapping
    @PageableAsQueryParam //Le dice a Swagger: "Genera campos individuales para paginación"
    public ResponseEntity<Page<ProductResponseDto>> getProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            //Ocultamos el objeto Pageable original al tener los campos individuales
            @Parameter(hidden = true) @PageableDefault(size = 10, sort = "name") Pageable pageable
    ) {

        pageable = sanitizePageable(pageable);

        if(name != null) {
            return ResponseEntity.ok(productService.findByName(name, pageable));
        }

        if(categoryId != null) {
            return ResponseEntity.ok(productService.findByCategory(categoryId, pageable));
        }

        if (minPrice != null && maxPrice != null) {
            return ResponseEntity.ok(productService.findAllByPriceBetween(minPrice, maxPrice, pageable));
        }

        if (minPrice != null) {
            return ResponseEntity.ok(productService.findAllByPriceGreaterThan(minPrice, pageable));
        }

        if (maxPrice != null) {
            return ResponseEntity.ok(productService.findAllByPriceLessThan(maxPrice, pageable));
        }

        return ResponseEntity.ok(productService.findAllByActiveTrue(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDto> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.findByIdDto(id));
    }

    @PostMapping
    public ResponseEntity<Void> createProduct(@Valid @RequestBody ProductRequestDto productRequestDto) {
        productService.saveProduct(productRequestDto);
        return  ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequestDto productRequestDto) {
        productService.updateProduct(id, productRequestDto);
        return  ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    private Pageable sanitizePageable(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                throw new IllegalArgumentException("Invalid sort field: " + order.getProperty());
            }
        }
        return pageable;
    }



}
