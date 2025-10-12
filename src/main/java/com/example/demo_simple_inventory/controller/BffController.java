package com.example.demo_simple_inventory.controller;

import com.example.demo_simple_inventory.dto.BffResponseDto;
import com.example.demo_simple_inventory.dto.InventoryProductDto;
import com.example.demo_simple_inventory.dto.ResponseStatusDto;
import com.example.demo_simple_inventory.dto.ShoppingOrderDto;
import com.example.demo_simple_inventory.exception.CustomException;
import com.example.demo_simple_inventory.service.BffService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Backend for Frontend (BFF) Controller
 *
 * Provides endpoints for orchestrating distributed transactions across multiple services.
 * This controller focuses on operations that require coordination between inventory and
 * order services within a single ScalarDB distributed transaction.
 *
 * For simple CRUD operations, use the respective service controllers directly:
 * - /inventory-product/* for inventory operations
 * - /shopping-order/* for order operations
 */
@RequestMapping(value = "/bff")
@RestController
public class BffController {

    @Autowired
    private BffService bffService;

    /**
     * Place an order with distributed transaction coordination
     *
     * This endpoint orchestrates a complex operation involving:
     * - Inventory validation and stock decrement
     * - Order creation
     * All within a single distributed transaction coordinated via X-Transaction-ID header.
     *
     * The BFF service starts a transaction, propagates the transaction ID to remote
     * services via HTTP headers, and commits/rolls back based on the outcome.
     *
     * @param orderDto Order details (productId, orderQty, etc.)
     * @return Response status indicating success or failure
     */
    @PostMapping("/place-order")
    public ResponseEntity<ResponseStatusDto> placeOrder(@RequestBody ShoppingOrderDto orderDto) {
        return ResponseEntity.ok(bffService.placeOrder(orderDto));
    }

    @ExceptionHandler(value = CustomException.class)
    public ResponseEntity<ResponseStatusDto> handleCustomException(CustomException ex) {
        return switch (ex.getErrorCode()) {
            case 9100 -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.BAD_REQUEST);
            case 9200, 9300 -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.INTERNAL_SERVER_ERROR);
            case 9400 -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.BAD_REQUEST);
            default -> new ResponseEntity<>(ResponseStatusDto.builder().code(ex.getErrorCode()).message(ex.getMessage()).build(), HttpStatus.INTERNAL_SERVER_ERROR);
        };
    }
}
