package com.example.shopapp.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    PRODUCT_NOT_FOUND("PRODUCT_NOT_FOUND", "상품을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    MEMBER_NOT_FOUND("MEMBER_NOT_FOUND", "등록자를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    INVALID_PRODUCT_NAME("INVALID_PRODUCT_NAME", "상품명은 비어 있을 수 없습니다.", HttpStatus.BAD_REQUEST),
    INVALID_PRODUCT_DESCRIPTION("INVALID_PRODUCT_DESCRIPTION", "상품 설명은 비어 있을 수 없습니다.", HttpStatus.BAD_REQUEST),
    INVALID_PRODUCT_PRICE("INVALID_PRODUCT_PRICE", "상품 가격은 0보다 커야 합니다.", HttpStatus.BAD_REQUEST),
    INTERNAL_SERVER_ERROR("INTERNAL_SERVER_ERROR", "서버 오류가 발생했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus status;
}
