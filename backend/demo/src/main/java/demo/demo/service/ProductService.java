package demo.demo.service;

import demo.demo.domain.Product;
import demo.demo.dto.ProductRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.ProductRepository;
import demo.demo.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<Product> getAllActive() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return productRepository.findBySalonIdAndActiveTrue(salonId);
    }

    @Transactional(readOnly = true)
    public List<Product> getAllDeactivated() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return productRepository.findBySalonIdAndActiveFalse(salonId);
    }

    @Transactional(readOnly = true)
    public Product getById(UUID id) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return productRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    @Transactional
    public Product create(ProductRequest request) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        if (productRepository.existsBySalonIdAndCode(salonId, request.getCode())) {
            throw new BusinessRuleException("Product code already exists: " + request.getCode());
        }

        Product product = new Product();
        product.setSalonId(salonId);
        product.setCode(request.getCode());
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        return productRepository.save(product);
    }

    @Transactional
    public Product update(UUID id, ProductRequest request) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Product product = getById(id);

        if (!product.getCode().equals(request.getCode())
                && productRepository.existsBySalonIdAndCode(salonId, request.getCode())) {
            throw new BusinessRuleException("Product code already exists: " + request.getCode());
        }

        product.setCode(request.getCode());
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());

        return productRepository.save(product);
    }

    @Transactional
    public Product adjustStock(UUID id, int quantityDelta) {
        Product product = getById(id);
        if (quantityDelta > 0) {
            product.increaseStock(quantityDelta);
        } else {
            product.decreaseStock(Math.abs(quantityDelta));
        }
        return productRepository.save(product);
    }

    @Transactional
    public void deactivate(UUID id) {
        Product product = getById(id);
        product.setActive(false);
        productRepository.save(product);
    }

    @Transactional
    public void reactivate(UUID id) {
        Product product = getById(id);
        product.setActive(true);
        productRepository.save(product);
    }

    @Transactional
    public void hardDelete(UUID id) {
        Product product = getById(id);
        productRepository.delete(product);
    }
}
