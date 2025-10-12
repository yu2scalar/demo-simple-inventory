package com.example.demo_simple_inventory.controller;

import com.example.demo_simple_inventory.service.InventoryProductService;
import com.example.demo_simple_inventory.dto.InventoryProductDto;
import com.example.demo_simple_inventory.dto.ResponseStatusDto;
import com.example.demo_simple_inventory.dto.SqlCommandDto;
import com.example.demo_simple_inventory.exception.CustomException;
import com.scalar.db.exception.transaction.CrudException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

@RequestMapping(value = "/inventory-product")
@RestController
public class InventoryProductController {
    @Autowired
    private InventoryProductService productService;

    @PostMapping
    public ResponseEntity<ResponseStatusDto> insertInventoryProduct(@RequestBody InventoryProductDto productDto) {
        return ResponseEntity.ok(productService.insertInventoryProduct(productDto));
    }

    @PostMapping("/upsert")
    public ResponseEntity<ResponseStatusDto> upsertInventoryProduct(@RequestBody InventoryProductDto productDto) {
        return ResponseEntity.ok(productService.upsertInventoryProduct(productDto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryProductDto> getInventoryProduct(@PathVariable("id") Integer id) {
        InventoryProductDto productDto = InventoryProductDto.builder()
            .id(id)
            .build();
        return ResponseEntity.ok(productService.getInventoryProduct(productDto));
    }

    @GetMapping("/tx/{id}")
    public ResponseEntity<InventoryProductDto> getInventoryProductTx(
            @PathVariable("id") Integer id,
            @RequestHeader("X-Transaction-ID") String transactionId) {
        InventoryProductDto productDto = InventoryProductDto.builder()
                .id(id)
                .build();
        return ResponseEntity.ok(productService.getInventoryProductWithTx(productDto, transactionId));
    }

    @PutMapping
    public ResponseEntity<ResponseStatusDto> updateInventoryProduct(@RequestBody InventoryProductDto productDto) {
        return ResponseEntity.ok(productService.updateInventoryProduct(productDto));
    }

    @PutMapping("/tx")
    public ResponseEntity<ResponseStatusDto> updateInventoryProductTx(
            @RequestBody InventoryProductDto productDto,
            @RequestHeader("X-Transaction-ID") String transactionId) {
        return ResponseEntity.ok(productService.updateInventoryProductWithTx(productDto, transactionId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResponseStatusDto> deleteInventoryProduct(@PathVariable("id") Integer id) {
        InventoryProductDto productDto = InventoryProductDto.builder()
            .id(id)
            .build();
        return ResponseEntity.ok(productService.deleteInventoryProduct(productDto));
    }

    @GetMapping("/scan-by-pk/{id}")
    public ResponseEntity<List<InventoryProductDto>> getInventoryProductByPk(@PathVariable("id") Integer id) {
        InventoryProductDto productDto = InventoryProductDto.builder()
            .id(id)
            .build();
        return ResponseEntity.ok(productService.getInventoryProductListByPk(productDto));
    }

    @GetMapping("/scan-all")
    public ResponseEntity<List<InventoryProductDto>> getInventoryProductListAll() {
        return ResponseEntity.ok(productService.getInventoryProductListAll());
    }

    @PostMapping("/execute-sql")
    public ResponseEntity<List<InventoryProductDto>> executeSQL(@RequestBody SqlCommandDto sqlCommandDto) {
        return ResponseEntity.ok(productService.executeSQL(sqlCommandDto));
    }

    @ExceptionHandler(value = CustomException.class)
    public ResponseEntity<ResponseStatusDto> handleScalarDbException(CustomException ex) {
        // Modify the error message with more user-friendly details
        return switch (ex.getErrorCode()) {
            case 9100 -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.BAD_REQUEST);
            case 9200, 9300 -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.INTERNAL_SERVER_ERROR);
            case 9400 -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.BAD_REQUEST);
            default -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.INTERNAL_SERVER_ERROR);
        };
    }
}