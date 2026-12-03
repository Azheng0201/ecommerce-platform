package com.ecommerce.product.repository;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import com.ecommerce.product.entity.ProductDoc;

@Repository
public interface ProductRepository extends ElasticsearchRepository<ProductDoc, Long> {
    
}
