package com.example.demo_simple_inventory.service;

import com.example.demo_simple_inventory.model.InventoryProduct;
import com.example.demo_simple_inventory.dto.InventoryProductDto;
import com.example.demo_simple_inventory.dto.ResponseStatusDto;
import com.example.demo_simple_inventory.dto.SqlCommandDto;
import com.example.demo_simple_inventory.exception.CustomException;
import com.example.demo_simple_inventory.mapper.InventoryProductMapper;
import com.example.demo_simple_inventory.repository.InventoryProductRepository;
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
public class InventoryProductService {
    DistributedTransactionManager manager;
    SqlSessionFactory sqlSessionFactory;

    @Autowired
    InventoryProductRepository productRepository;

    public InventoryProductService(DistributedTransactionManager manager, SqlSessionFactory sqlSessionFactory) throws InstantiationException, IllegalAccessException {
        this.manager = manager;
        this.sqlSessionFactory = sqlSessionFactory;
    }

    // Execute SQL Command
    public List<InventoryProductDto> executeSQL(SqlCommandDto sqlCommandDto) throws CustomException {
        SqlSession sqlSession = null;

        try {
            sqlSession = sqlSessionFactory.createSqlSession();
            String sqlCommand = sqlCommandDto.getSqlCommand();

            // Begin a transaction
            sqlSession.begin();

            List<InventoryProductDto> result;
            if (isDmlOperation(sqlCommand)) {
                // Handle DML operations (INSERT, UPDATE, DELETE)
                ResultSet resultSet = sqlSession.execute(sqlCommand);
                // For DML operations, return empty list but operation was successful
                result = new ArrayList<>();
            } else {
                // Handle SELECT operations
                ExecuteSqlUtil<InventoryProduct> executeSql = new ExecuteSqlUtil<>(InventoryProduct.class);
                List<InventoryProduct> productList = executeSql.executeSQL(sqlSession, sqlCommand);
                result = InventoryProductMapper.mapToInventoryProductDtoList(productList);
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

    // Create Record
    public ResponseStatusDto insertInventoryProduct(InventoryProductDto productDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            transaction = manager.start();
            product = productRepository.insertInventoryProduct(transaction, product);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Upsert Record
    public ResponseStatusDto upsertInventoryProduct(InventoryProductDto productDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            transaction = manager.start();
            product = productRepository.upsertInventoryProduct(transaction, product);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve Record with TxID
    public InventoryProductDto getInventoryProductWithTx(InventoryProductDto productDto, String transactionId) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            transaction = manager.resume(transactionId);
            product = productRepository.getInventoryProduct(transaction, product);
            return InventoryProductMapper.mapToInventoryProductDto(product);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve Record
    public InventoryProductDto getInventoryProduct(InventoryProductDto productDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            transaction = manager.start();
            product = productRepository.getInventoryProduct(transaction, product);
            transaction.commit();
            return InventoryProductMapper.mapToInventoryProductDto(product);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Update Record
    public ResponseStatusDto updateInventoryProduct(InventoryProductDto productDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            transaction = manager.start();
            product = productRepository.updateInventoryProduct(transaction, product);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }


    // Update Record with TxID
    public ResponseStatusDto updateInventoryProductWithTx(InventoryProductDto productDto, String transactionId) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            transaction = manager.resume(transactionId);
            product = productRepository.updateInventoryProduct(transaction, product);
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Delete Record
    public ResponseStatusDto deleteInventoryProduct(InventoryProductDto productDto) throws CustomException {
        DistributedTransaction transaction = null;
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            transaction = manager.start();
            productRepository.deleteInventoryProduct(transaction, product);
            transaction.commit();
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve All Records
    public List<InventoryProductDto> getInventoryProductListAll() throws CustomException {
        DistributedTransaction transaction = null;
        List<InventoryProduct> productList = new ArrayList<>();
        try {
            transaction = manager.start();
            productList = productRepository.getInventoryProductListAll(transaction);
            transaction.commit();
            return InventoryProductMapper.mapToInventoryProductDtoList(productList);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve Records by Partition Key
    public List<InventoryProductDto> getInventoryProductListByPk(InventoryProductDto productDto) throws CustomException {
        DistributedTransaction transaction = null;
        List<InventoryProduct> productList = new ArrayList<>();
        try {
            InventoryProduct product = InventoryProductMapper.mapToInventoryProduct(productDto);
            Key partitionKey = product.getPartitionKey();
            transaction = manager.start();
            productList = productRepository.getInventoryProductListByPk(transaction, partitionKey);
            transaction.commit();
            return InventoryProductMapper.mapToInventoryProductDtoList(productList);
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