package com.example.demo_simple_inventory.mapper;

import com.example.demo_simple_inventory.model.InventoryProduct;
import com.example.demo_simple_inventory.dto.InventoryProductDto;
import java.util.ArrayList;
import java.util.List;
import org.modelmapper.ModelMapper;

public class InventoryProductMapper {
    private static final ModelMapper modelMapper = new ModelMapper();

    // Convert Model to DTO
    public static InventoryProductDto mapToInventoryProductDto(InventoryProduct product) {
        return modelMapper.map(product, InventoryProductDto.class);
    }

    // Convert DTO to Model
    public static InventoryProduct mapToInventoryProduct(InventoryProductDto productDto) {
        return modelMapper.map(productDto, InventoryProduct.class);
    }

    // Convert Model List to DTO List
    public static List<InventoryProductDto> mapToInventoryProductDtoList(List<InventoryProduct> productList) {
        List<InventoryProductDto> productDtoList = new ArrayList<>();
        for (InventoryProduct product : productList) {
            productDtoList.add(mapToInventoryProductDto(product));
        }
        return productDtoList;
    }
}