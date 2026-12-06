package com.SearchService.FiguringOut.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public record BulkIndexResponse(int indexedCount) {
}
