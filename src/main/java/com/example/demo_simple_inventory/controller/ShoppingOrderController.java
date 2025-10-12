package com.example.demo_simple_inventory.controller;

import com.example.demo_simple_inventory.service.ShoppingOrderService;
import com.example.demo_simple_inventory.dto.ShoppingOrderDto;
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

@RequestMapping(value = "/shopping-order")
@RestController
public class ShoppingOrderController {
    @Autowired
    private ShoppingOrderService orderService;

    @PostMapping
    public ResponseEntity<ResponseStatusDto> insertShoppingOrder(@RequestBody ShoppingOrderDto orderDto) {
        return ResponseEntity.ok(orderService.insertShoppingOrder(orderDto));
    }

    @PostMapping("/tx")
    public ResponseEntity<ResponseStatusDto> insertShoppingOrderTx(
            @RequestBody ShoppingOrderDto orderDto,
            @RequestHeader("X-Transaction-ID") String transactionId) {
        return ResponseEntity.ok(orderService.insertShoppingOrderWithTx(orderDto, transactionId));
    }

    @PostMapping("/place-order")
    public ResponseEntity<ResponseStatusDto> placeOrder(@RequestBody ShoppingOrderDto orderDto) {
        return ResponseEntity.ok(orderService.placeOrder(orderDto));
    }

    @PostMapping("/upsert")
    public ResponseEntity<ResponseStatusDto> upsertShoppingOrder(@RequestBody ShoppingOrderDto orderDto) {
        return ResponseEntity.ok(orderService.upsertShoppingOrder(orderDto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ShoppingOrderDto> getShoppingOrder(@PathVariable("id") String id) {
        ShoppingOrderDto orderDto = ShoppingOrderDto.builder()
            .id(id)
            .build();
        return ResponseEntity.ok(orderService.getShoppingOrder(orderDto));
    }

    @PutMapping
    public ResponseEntity<ResponseStatusDto> updateShoppingOrder(@RequestBody ShoppingOrderDto orderDto) {
        return ResponseEntity.ok(orderService.updateShoppingOrder(orderDto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResponseStatusDto> deleteShoppingOrder(@PathVariable("id") String id) {
        ShoppingOrderDto orderDto = ShoppingOrderDto.builder()
            .id(id)
            .build();
        return ResponseEntity.ok(orderService.deleteShoppingOrder(orderDto));
    }

    @GetMapping("/scan-by-pk/{id}")
    public ResponseEntity<List<ShoppingOrderDto>> getShoppingOrderByPk(@PathVariable("id") String id) {
        ShoppingOrderDto orderDto = ShoppingOrderDto.builder()
            .id(id)
            .build();
        return ResponseEntity.ok(orderService.getShoppingOrderListByPk(orderDto));
    }

    @GetMapping("/scan-all")
    public ResponseEntity<List<ShoppingOrderDto>> getShoppingOrderListAll() {
        return ResponseEntity.ok(orderService.getShoppingOrderListAll());
    }

    @PostMapping("/execute-sql")
    public ResponseEntity<List<ShoppingOrderDto>> executeSQL(@RequestBody SqlCommandDto sqlCommandDto) {
        return ResponseEntity.ok(orderService.executeSQL(sqlCommandDto));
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