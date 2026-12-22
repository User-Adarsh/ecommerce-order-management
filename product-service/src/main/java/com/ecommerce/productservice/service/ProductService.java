package com.ecommerce.productservice.service;

import com.ecommerce.productservice.dto.ProductResponse;
import com.ecommerce.productservice.exception.ProductNotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {

    private final List<ProductResponse> products = List.of(

            new ProductResponse(
                    1L,
                    "iPhone 16",
                    "Apple iPhone 16 128GB",
                    new BigDecimal("69999.00"),
                    "Electronics"
            ),

            new ProductResponse(
                    2L,
                    "Samsung Galaxy S25",
                    "Samsung Galaxy S25 256GB",
                    new BigDecimal("74999.00"),
                    "Electronics"
            ),

            new ProductResponse(
                    3L,
                    "MacBook Air M4",
                    "Apple MacBook Air 16GB RAM",
                    new BigDecimal("99999.00"),
                    "Laptops"
            ),

            new ProductResponse(
                    4L,
                    "Sony WH-1000XM5",
                    "Wireless Noise Cancelling Headphones",
                    new BigDecimal("24999.00"),
                    "Accessories"
            ),

            new ProductResponse(
                    5L,
                    "Logitech MX Master 3S",
                    "Wireless Bluetooth Mouse",
                    new BigDecimal("8999.00"),
                    "Accessories"
            )
    );

    public List<ProductResponse> getAllProducts() {
        return products;
    }

    public ProductResponse getProductById(Long id) {

        return products.stream()
                .filter(product -> product.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new ProductNotFoundException(id));
    }
}