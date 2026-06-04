package com.example.shopapp.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ProductCreateRequest {

    private Long sellerId;
    private String name;
    private String description;
    private Integer price;
}
