package com.example.demo_simple_inventory.repository;

import com.example.demo_simple_inventory.model.InventoryProduct;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.scalar.db.api.*;
import com.scalar.db.exception.transaction.*;
import com.scalar.db.io.Key;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryProductRepository {

    private int scanLimit = 100; // Default scan limit
    
    public void setScanLimit(int scanLimit) {
        this.scanLimit = scanLimit;
    }
    
    public int getScanLimit() {
        return scanLimit;
    }

    // Get Record by Partition & Clustering Key
    public InventoryProduct getInventoryProduct(DistributedTransaction transaction, InventoryProduct product) throws CrudException {
        Key partitionKey = product.getPartitionKey();
        
        Get get = Get.newBuilder()
            .namespace(InventoryProduct.NAMESPACE)
            .table(InventoryProduct.TABLE)
            .partitionKey(partitionKey)
            
            .projections(InventoryProduct.ID, InventoryProduct.PRODUCT_NAME, InventoryProduct.STOCK)
            .build();
        Optional<Result> result = transaction.get(get);
        if (result.isEmpty()) {
            throw new RuntimeException("No record found in InventoryProduct");
        }
        return buildInventoryProduct(result.get());
    }

    // Insert Record
    public InventoryProduct insertInventoryProduct(DistributedTransaction transaction, InventoryProduct product) throws CrudException {
        Key partitionKey = product.getPartitionKey();
        
        Insert insert = Insert.newBuilder()
            .namespace(InventoryProduct.NAMESPACE)
            .table(InventoryProduct.TABLE)
            .partitionKey(partitionKey)
            .textValue(InventoryProduct.PRODUCT_NAME, product.getProductName())
            .intValue(InventoryProduct.STOCK, product.getStock())
            .build();
        transaction.insert(insert);
        return product;
    }

    // Update Record
    public InventoryProduct updateInventoryProduct(DistributedTransaction transaction, InventoryProduct product) throws CrudException {
        Key partitionKey = product.getPartitionKey();
        
        MutationCondition condition = ConditionBuilder.updateIfExists();

        Update update = Update.newBuilder()
            .namespace(InventoryProduct.NAMESPACE)
            .table(InventoryProduct.TABLE)
            .partitionKey(partitionKey)
            .textValue(InventoryProduct.PRODUCT_NAME, product.getProductName())
            .intValue(InventoryProduct.STOCK, product.getStock())
            .condition(condition)
            .build();
        transaction.update(update);
        return product;
    }

    // Upsert Record
    public InventoryProduct upsertInventoryProduct(DistributedTransaction transaction, InventoryProduct product) throws CrudException {
        Key partitionKey = product.getPartitionKey();
        
        Upsert upsert = Upsert.newBuilder()
            .namespace(InventoryProduct.NAMESPACE)
            .table(InventoryProduct.TABLE)
            .partitionKey(partitionKey)
            .textValue(InventoryProduct.PRODUCT_NAME, product.getProductName())
            .intValue(InventoryProduct.STOCK, product.getStock())
            .build();
        transaction.upsert(upsert);
        return product;
    }

    // Delete Record
    public void deleteInventoryProduct(DistributedTransaction transaction, InventoryProduct product) throws CrudException {
        Key partitionKey = product.getPartitionKey();
        
        MutationCondition condition = ConditionBuilder.deleteIfExists();
        Delete delete = Delete.newBuilder()
            .namespace(InventoryProduct.NAMESPACE)
            .table(InventoryProduct.TABLE)
            .partitionKey(partitionKey)
            
            .condition(condition)
            .build();
        transaction.delete(delete);
    }

    // Scan All Records
    public List<InventoryProduct> getInventoryProductListAll(DistributedTransaction transaction) throws CrudException {
        Scan scan = Scan.newBuilder()
            .namespace(InventoryProduct.NAMESPACE)
            .table(InventoryProduct.TABLE)
            .all()
            .projections(InventoryProduct.ID, InventoryProduct.PRODUCT_NAME, InventoryProduct.STOCK)
            .limit(scanLimit)
            .build();
        List<Result> results = transaction.scan(scan);
        List<InventoryProduct> productList = new ArrayList<>();
        for (Result result : results) {
            productList.add(buildInventoryProduct(result));
        }
        return productList;
    }

    // Scan Records by Partition Key
    public List<InventoryProduct> getInventoryProductListByPk(DistributedTransaction transaction, Key partitionKey) throws CrudException {
        Scan scan = Scan.newBuilder()
            .namespace(InventoryProduct.NAMESPACE)
            .table(InventoryProduct.TABLE)
            .partitionKey(partitionKey)
            .projections(InventoryProduct.ID, InventoryProduct.PRODUCT_NAME, InventoryProduct.STOCK)
            .limit(scanLimit)
            .build();
        List<Result> results = transaction.scan(scan);
        List<InventoryProduct> productList = new ArrayList<>();
        for (Result result : results) {
            productList.add(buildInventoryProduct(result));
        }
        return productList;
    }

    // Object Builder from ScalarDB Result
    private InventoryProduct buildInventoryProduct(Result result) {
        return InventoryProduct.builder()
            .id(result.getInt(InventoryProduct.ID))
            .productName(result.getText(InventoryProduct.PRODUCT_NAME))
            .stock(result.getInt(InventoryProduct.STOCK))
            .build();
    }
}