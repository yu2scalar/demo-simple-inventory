package com.example.demo_simple_inventory.service;

import com.example.demo_simple_inventory.dto.*;
import com.example.demo_simple_inventory.exception.CustomException;
import com.example.demo_simple_inventory.mapper.ShoppingOrderMapper;
import com.example.demo_simple_inventory.model.InventoryProduct;
import com.example.demo_simple_inventory.model.ShoppingOrder;
import com.example.demo_simple_inventory.repository.InventoryProductRepository;
import com.example.demo_simple_inventory.repository.ShoppingOrderRepository;
import com.scalar.db.api.DistributedTransaction;
import com.scalar.db.api.DistributedTransactionManager;
import com.scalar.db.exception.transaction.RollbackException;
import com.scalar.db.exception.transaction.TransactionException;
import com.scalar.db.exception.transaction.UnknownTransactionStatusException;
import com.scalar.db.exception.transaction.UnsatisfiedConditionException;
import com.scalar.db.sql.SqlSession;
import com.scalar.db.sql.SqlSessionFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Backend for Frontend (BFF) Service
 *
 * Orchestrates distributed transactions across multiple microservices by:
 * - Starting a ScalarDB distributed transaction locally
 * - Propagating the transaction ID to remote services via X-Transaction-ID HTTP header
 * - Coordinating operations across inventory and order services within a single transaction
 */
@Slf4j
@Service
public class BffService {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${server.port:8080}")
    private String serverPort;

    private static final String BASE_URL = "http://localhost:";

    DistributedTransactionManager manager;
    SqlSessionFactory sqlSessionFactory;

    public BffService(DistributedTransactionManager manager, SqlSessionFactory sqlSessionFactory) throws InstantiationException, IllegalAccessException {
        this.manager = manager;
        this.sqlSessionFactory = sqlSessionFactory;
    }

    /**
     * Place an order with distributed transaction coordination
     *
     * This method demonstrates the BFF pattern with ScalarDB distributed transactions:
     * 1. Starts a distributed transaction
     * 2. Retrieves product inventory via REST (passing transaction ID in header)
     * 3. Validates stock availability
     * 4. Updates inventory stock via REST (within same transaction)
     * 5. Creates order record via REST (within same transaction)
     * 6. Commits the transaction if all operations succeed
     *
     * The transaction ID is propagated via X-Transaction-ID HTTP header, allowing
     * remote services to resume and participate in the same distributed transaction.
     *
     * @param orderDto Order details including productId and orderQty
     * @return Response status indicating success or failure
     * @throws CustomException if transaction fails (stock insufficient, network error, etc.)
     */
    public ResponseStatusDto placeOrder(ShoppingOrderDto orderDto) throws CustomException {
        String urlProductGet = BASE_URL + serverPort + "/inventory-product/tx/" + orderDto.getProductId();
        String urlProductUpdate = BASE_URL + serverPort + "/inventory-product/tx";
        String urlOrder = BASE_URL + serverPort + "/shopping-order/tx";

        DistributedTransaction transaction = null;
        try {
            // Start distributed transaction and get transaction ID
            transaction = manager.start();
            String transactionId = transaction.getId();

            // Create HTTP headers with transaction ID for propagation to remote services
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("X-Transaction-ID", transactionId);
            org.springframework.http.HttpEntity<InventoryProductDto> productEntity =
                new org.springframework.http.HttpEntity<>(headers);

            // Step 1: Get product inventory (remote service resumes transaction via header)
            ResponseEntity<InventoryProductDto> response = restTemplate.exchange(
                    urlProductGet,
                    org.springframework.http.HttpMethod.GET,
                    productEntity,
                    InventoryProductDto.class
            );
            InventoryProductDto product = response.getBody();

            // Step 2: Validate stock availability
            if(product.getStock() < orderDto.getOrderQty()){
                throw new RuntimeException("We are out of stock.");
            }

            // Step 3: Update inventory stock (decrement by order quantity)
            product.setStock(product.getStock() - orderDto.getOrderQty());
            org.springframework.http.HttpEntity<InventoryProductDto> updateEntity =
                new org.springframework.http.HttpEntity<>(product, headers);
            restTemplate.exchange(
                    urlProductUpdate,
                    org.springframework.http.HttpMethod.PUT,
                    updateEntity,
                    ResponseStatusDto.class
            );

            // Step 4: Insert order record
            org.springframework.http.HttpEntity<ShoppingOrderDto> orderEntity =
                new org.springframework.http.HttpEntity<>(orderDto, headers);
            ResponseEntity<ResponseStatusDto> responseOrder = restTemplate.exchange(
                    urlOrder,
                    org.springframework.http.HttpMethod.POST,
                    orderEntity,
                    ResponseStatusDto.class
            );

            // Step 5: Commit the distributed transaction
            transaction.commit();
            return responseOrder.getBody();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    /**
     * Handle transaction exceptions by rolling back the distributed transaction
     */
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

    /**
     * Map exceptions to custom error codes
     *
     * @param e Exception to map
     * @return Error code (9100-9500 range)
     */
    private int determineErrorCode(Exception e) {
        if (e instanceof UnsatisfiedConditionException) return 9100;
        if (e instanceof UnknownTransactionStatusException) return 9200;
        if (e instanceof TransactionException) return 9300;
        if (e instanceof RuntimeException) return 9400;
        return 9500;
    }
}
