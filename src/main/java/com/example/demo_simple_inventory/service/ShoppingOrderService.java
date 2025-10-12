package com.example.demo_simple_inventory.service;

import com.example.demo_simple_inventory.model.InventoryProduct;
import com.example.demo_simple_inventory.model.ShoppingOrder;
import com.example.demo_simple_inventory.dto.ShoppingOrderDto;
import com.example.demo_simple_inventory.dto.ResponseStatusDto;
import com.example.demo_simple_inventory.dto.SqlCommandDto;
import com.example.demo_simple_inventory.exception.CustomException;
import com.example.demo_simple_inventory.mapper.ShoppingOrderMapper;
import com.example.demo_simple_inventory.repository.InventoryProductRepository;
import com.example.demo_simple_inventory.repository.ShoppingOrderRepository;
import com.example.demo_simple_inventory.util.ExecuteSqlUtil;
import com.scalar.db.api.DistributedTransaction;
import com.scalar.db.api.DistributedTransactionManager;
import com.scalar.db.io.Key;
import com.scalar.db.exception.transaction.*;
import com.scalar.db.sql.ResultSet;
import com.scalar.db.sql.SqlSession;
import com.scalar.db.sql.SqlSessionFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ShoppingOrderService {
    DistributedTransactionManager manager;
    SqlSessionFactory sqlSessionFactory;

    @Autowired
    ShoppingOrderRepository orderRepository;

    @Autowired
    InventoryProductRepository productRepository;


    public ShoppingOrderService(DistributedTransactionManager manager, SqlSessionFactory sqlSessionFactory) throws InstantiationException, IllegalAccessException {
        this.manager = manager;
        this.sqlSessionFactory = sqlSessionFactory;
    }

    // Execute SQL Command
    public List<ShoppingOrderDto> executeSQL(SqlCommandDto sqlCommandDto) throws CustomException {
        SqlSession sqlSession = null;

        try {
            sqlSession = sqlSessionFactory.createSqlSession();
            String sqlCommand = sqlCommandDto.getSqlCommand();

            // Begin a transaction
            sqlSession.begin();

            List<ShoppingOrderDto> result;
            if (isDmlOperation(sqlCommand)) {
                // Handle DML operations (INSERT, UPDATE, DELETE)
                ResultSet resultSet = sqlSession.execute(sqlCommand);
                // For DML operations, return empty list but operation was successful
                result = new ArrayList<>();
            } else {
                // Handle SELECT operations
                ExecuteSqlUtil<ShoppingOrder> executeSql = new ExecuteSqlUtil<>(ShoppingOrder.class);
                List<ShoppingOrder> orderList = executeSql.executeSQL(sqlSession, sqlCommand);
                result = ShoppingOrderMapper.mapToShoppingOrderDtoList(orderList);
            }

            sqlSession.commit();
            return result;
        } catch (Exception e) {
            handleSqlSessionException(e, sqlSession);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Helper method to detect DML operations
    private boolean isDmlOperation(String sqlCommand) {
        String trimmedCommand = sqlCommand.trim().toUpperCase();
        return trimmedCommand.startsWith("INSERT") || 
               trimmedCommand.startsWith("UPDATE") || 
               trimmedCommand.startsWith("DELETE");
    }

    // Place Order
    public ResponseStatusDto placeOrder(ShoppingOrderDto orderDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            InventoryProduct product = InventoryProduct.builder()
                    .id(orderDto.getProductId())
                    .build();

            transaction = manager.start();

            // Get Inventory Info
            product = productRepository.getInventoryProduct(transaction, product);

            // Check Stock
            if(product.getStock() < order.getOrderQty()){
                throw new RuntimeException("We are out of stock.");
            }

            // Set new stock value
            product.setStock(product.getStock() - order.getOrderQty());
            productRepository.updateInventoryProduct(transaction, product);

            // Insert Order
            order = orderRepository.insertShoppingOrder(transaction, order);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Create Record
    public ResponseStatusDto insertShoppingOrder(ShoppingOrderDto orderDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            transaction = manager.start();
            order = orderRepository.insertShoppingOrder(transaction, order);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Create Record with TxID
    public ResponseStatusDto insertShoppingOrderWithTx(ShoppingOrderDto orderDto, String transactionId) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            transaction = manager.resume(transactionId);
            order = orderRepository.insertShoppingOrder(transaction, order);
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Upsert Record
    public ResponseStatusDto upsertShoppingOrder(ShoppingOrderDto orderDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            transaction = manager.start();
            order = orderRepository.upsertShoppingOrder(transaction, order);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve Record
    public ShoppingOrderDto getShoppingOrder(ShoppingOrderDto orderDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            transaction = manager.start();
            order = orderRepository.getShoppingOrder(transaction, order);
            transaction.commit();
            return ShoppingOrderMapper.mapToShoppingOrderDto(order);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Update Record
    public ResponseStatusDto updateShoppingOrder(ShoppingOrderDto orderDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            transaction = manager.start();
            order = orderRepository.updateShoppingOrder(transaction, order);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Delete Record
    public ResponseStatusDto deleteShoppingOrder(ShoppingOrderDto orderDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            transaction = manager.start();
            orderRepository.deleteShoppingOrder(transaction, order);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve All Records
    public List<ShoppingOrderDto> getShoppingOrderListAll() throws CustomException {
        DistributedTransaction transaction = null;
        List<ShoppingOrder> orderList = new ArrayList<>();
        try {
            transaction = manager.start();
            orderList = orderRepository.getShoppingOrderListAll(transaction);
            transaction.commit();
            return ShoppingOrderMapper.mapToShoppingOrderDtoList(orderList);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve Records by Partition Key
    public List<ShoppingOrderDto> getShoppingOrderListByPk(ShoppingOrderDto orderDto) throws CustomException {
        DistributedTransaction transaction = null;
        List<ShoppingOrder> orderList = new ArrayList<>();
        try {
            ShoppingOrder order = ShoppingOrderMapper.mapToShoppingOrder(orderDto);
            Key partitionKey = order.getPartitionKey();
            transaction = manager.start();
            orderList = orderRepository.getShoppingOrderListByPk(transaction, partitionKey);
            transaction.commit();
            return ShoppingOrderMapper.mapToShoppingOrderDtoList(orderList);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    private void handleTransactionException(Exception e, DistributedTransaction transaction) {
        log.error(e.getMessage(), e);
        if (transaction != null) {
            try {
                transaction.rollback();
            } catch (RollbackException ex) {
                log.error(ex.getMessage(), ex);
            }
        }
    }

    private void handleSqlSessionException(Exception e, SqlSession sqlSession) {
        log.error(e.getMessage(), e);
        if (sqlSession != null) {
            try {
                sqlSession.rollback();
            } catch (Exception ex) {
                log.error(ex.getMessage(), ex);
            }
        }
    }

    private int determineErrorCode(Exception e) {
        if (e instanceof UnsatisfiedConditionException) return 9100;
        if (e instanceof UnknownTransactionStatusException) return 9200;
        if (e instanceof TransactionException) return 9300;
        if (e instanceof RuntimeException) return 9400;
        return 9500;
    }
}