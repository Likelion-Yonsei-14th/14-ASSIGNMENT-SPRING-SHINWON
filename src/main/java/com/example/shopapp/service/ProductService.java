package com.example.shopapp.service;

import com.example.shopapp.domain.Member;
import com.example.shopapp.domain.Product;
import com.example.shopapp.dto.ProductCreateRequest;
import com.example.shopapp.dto.ProductResponse;
import com.example.shopapp.dto.ProductUpdateRequest;
import com.example.shopapp.exception.BusinessException;
import com.example.shopapp.exception.ErrorCode;
import com.example.shopapp.repository.MemberRepository;
import com.example.shopapp.repository.ProductRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request) {
        validateProduct(request.getName(), request.getDescription(), request.getPrice());

        Member member = memberRepository.findById(request.getSellerId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        Product product = new Product(member, request.getName(), request.getDescription(), request.getPrice());
        Product savedProduct = productRepository.save(product);

        return ProductResponse.from(savedProduct);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {
        Product product = findProduct(productId);
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse updateProduct(Long productId, ProductUpdateRequest request) {
        Product product = findProduct(productId);
        validateProduct(request.getName(), request.getDescription(), request.getPrice());

        product.update(request.getName(), request.getDescription(), request.getPrice());

        return ProductResponse.from(product);
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Product product = findProduct(productId);
        productRepository.delete(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(String keyword) {
        return productRepository.findByNameContainingOrderByCreatedAtDesc(keyword)
                .stream()
                .map(ProductResponse::from)
                .toList();
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    private void validateProduct(String name, String description, Integer price) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_PRODUCT_NAME);
        }

        if (description == null || description.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_PRODUCT_DESCRIPTION);
        }

        if (price == null || price <= 0) {
            throw new BusinessException(ErrorCode.INVALID_PRODUCT_PRICE);
        }
    }
}
