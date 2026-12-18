package com.campus.delivery.server.service;

import com.campus.delivery.common.dto.CategorySaveRequest;
import com.campus.delivery.common.dto.ProductSaveRequest;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Category;
import com.campus.delivery.common.model.Product;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.CategoryDao;
import com.campus.delivery.server.dao.CategoryDaoJdbc;
import com.campus.delivery.server.dao.ProductDao;
import com.campus.delivery.server.dao.ProductDaoJdbc;
import com.campus.delivery.server.db.Db;
import com.campus.delivery.server.util.ImageStorage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 商家商品、分类、库存与图片管理（D02–D04）。
 */
public class ProductService {

    private final ProductDao productDao = new ProductDaoJdbc();
    private final CategoryDao categoryDao = new CategoryDaoJdbc();

    public List<Product> listMerchantProducts(long merchantId) {
        return Db.read(connection -> productDao.listByMerchant(connection, merchantId));
    }

    public List<Product> listAvailableProducts() {
        return Db.read(productDao::listAvailable);
    }

    public List<Category> listCategories(long merchantId) {
        return Db.read(connection -> categoryDao.listByMerchant(connection, merchantId));
    }

    public Category saveCategory(long merchantId, CategorySaveRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        String name = request.name == null ? "" : request.name.trim();
        if (name.isEmpty() || name.length() > 50) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "分类名称不能为空且不超过 50 字");
        }
        return Db.inTransaction(connection -> {
            Category category = new Category();
            category.setMerchantId(merchantId);
            category.setName(name);
            category.setSortOrder(request.sortOrder);
            if (request.id == null) {
                if (categoryDao.existsByName(connection, merchantId, name, null)) {
                    throw new BusinessException(ErrorCode.DUPLICATE, "分类名称已存在");
                }
                long id = categoryDao.insert(connection, category);
                return categoryDao.findById(connection, id)
                        .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "分类不存在"));
            }
            categoryDao.findById(connection, request.id)
                    .filter(existing -> existing.getMerchantId() == merchantId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "分类不存在"));
            if (categoryDao.existsByName(connection, merchantId, name, request.id)) {
                throw new BusinessException(ErrorCode.DUPLICATE, "分类名称已存在");
            }
            category.setId(request.id);
            int updated = categoryDao.update(connection, category);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
            }
            return categoryDao.findById(connection, request.id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "分类不存在"));
        });
    }

    public void deleteCategory(long merchantId, long categoryId) {
        Db.inTransaction(connection -> {
            categoryDao.findById(connection, categoryId)
                    .filter(existing -> existing.getMerchantId() == merchantId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "分类不存在"));
            if (categoryDao.countProducts(connection, categoryId) > 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "分类下还有商品，不能删除");
            }
            int deleted = categoryDao.delete(connection, categoryId, merchantId);
            if (deleted == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
            }
            return null;
        });
    }

    public Product saveProduct(long merchantId, ProductSaveRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        String name = request.name == null ? "" : request.name.trim();
        if (name.isEmpty() || name.length() > 100) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "商品名称不能为空且不超过 100 字");
        }
        if (request.price == null || request.price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "商品价格必须大于 0");
        }
        if (request.stock < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "库存不能为负数");
        }
        String description = request.description == null ? null : request.description.trim();
        if (description != null && description.length() > 500) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "商品描述不能超过 500 字");
        }

        return Db.inTransaction(connection -> {
            categoryDao.findById(connection, request.categoryId)
                    .filter(category -> category.getMerchantId() == merchantId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED, "分类不存在或不属于当前商家"));

            Product product;
            if (request.id == null) {
                product = new Product();
                product.setMerchantId(merchantId);
            } else {
                product = productDao.findById(connection, request.id)
                        .filter(existing -> existing.getMerchantId() == merchantId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商品不存在或不属于当前商家"));
            }
            product.setCategoryId(request.categoryId);
            product.setName(name);
            product.setPrice(request.price.setScale(2, RoundingMode.HALF_UP));
            product.setStock(request.stock);
            product.setDescription(description);
            product.setOnSale(request.onSale);
            if (request.imageBase64 != null && !request.imageBase64.isBlank()) {
                product.setImagePath(ImageStorage.save(request.imageBase64, request.imageFileName));
            }

            long productId;
            if (request.id == null) {
                productId = productDao.insert(connection, product);
            } else {
                int updated = productDao.update(connection, product);
                if (updated == 0) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "商品不存在或不属于当前商家");
                }
                productId = request.id;
            }
            return productDao.findById(connection, productId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商品不存在"));
        });
    }

    public void deleteProduct(long merchantId, long productId) {
        Db.inTransaction(connection -> {
            int deleted = productDao.delete(connection, productId, merchantId);
            if (deleted == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "商品不存在或不属于当前商家");
            }
            return null;
        });
    }

    public Product setOnSale(long merchantId, long productId, boolean onSale) {
        return Db.inTransaction(connection -> {
            requireOwnedProduct(connection, merchantId, productId);
            int updated = productDao.setOnSale(connection, productId, merchantId, onSale);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "商品不存在或不属于当前商家");
            }
            return productDao.findById(connection, productId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商品不存在"));
        });
    }

    public Product updateStock(long merchantId, long productId, int stock) {
        if (stock < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "库存不能为负数");
        }
        return Db.inTransaction(connection -> {
            requireOwnedProduct(connection, merchantId, productId);
            int updated = productDao.updateStock(connection, productId, merchantId, stock);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "商品不存在或不属于当前商家");
            }
            return productDao.findById(connection, productId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商品不存在"));
        });
    }

    private void requireOwnedProduct(java.sql.Connection connection, long merchantId, long productId)
            throws java.sql.SQLException {
        productDao.findById(connection, productId)
                .filter(product -> product.getMerchantId() == merchantId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商品不存在或不属于当前商家"));
    }
}
