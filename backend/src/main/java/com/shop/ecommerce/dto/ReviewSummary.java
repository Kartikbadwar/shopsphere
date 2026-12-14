package com.shop.ecommerce.dto;

import java.util.List;

public record ReviewSummary(double average, long count, List<ReviewResponse> reviews) {
}
