package com.msmepulse.service;

import com.msmepulse.dao.SupplierDAO;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Supplier;
import com.msmepulse.model.SupplierPriceComparison;
import com.msmepulse.util.ValidationUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SupplierService {
    private final SupplierDAO supplierDAO = new SupplierDAO();

    public long createSupplier(long businessId, Supplier supplier) {
        validateSupplier(supplier);
        supplier.setBusinessId(businessId);
        supplier.setActive(true);
        return supplierDAO.create(supplier);
    }

    public void updateSupplier(long businessId, Supplier supplier) {
        Supplier existing = supplierDAO.findById(supplier.getId(), businessId);
        if (existing == null) {
            throw new ResourceNotFoundException("Supplier not found.");
        }
        validateSupplier(supplier);
        boolean updated = supplierDAO.update(supplier, businessId);
        if (!updated) {
            throw new ResourceNotFoundException("Supplier not found.");
        }
    }

    public void setActive(long businessId, long supplierId, boolean active) {
        if (!supplierDAO.setActive(supplierId, businessId, active)) {
            throw new ResourceNotFoundException("Supplier not found.");
        }
    }

    public Supplier getSupplier(long businessId, long supplierId) {
        Supplier s = supplierDAO.findById(supplierId, businessId);
        if (s == null) {
            throw new ResourceNotFoundException("Supplier not found.");
        }
        return s;
    }

    public List<Supplier> listSuppliers(long businessId, String search, String statusFilter) {
        return supplierDAO.listByBusiness(businessId, search, statusFilter);
    }

    public List<Supplier> listActiveSuppliers(long businessId) {
        return supplierDAO.listByBusiness(businessId, null, "ACTIVE");
    }

    public List<SupplierPriceComparison> comparePrices(long businessId, Long productId) {
        return supplierDAO.findPriceComparisons(businessId, productId);
    }

    private void validateSupplier(Supplier supplier) {
        Map<String, String> errors = new LinkedHashMap<>();
        supplier.setName(ValidationUtil.trimToNull(supplier.getName()));
        supplier.setContactPerson(ValidationUtil.requireLength(ValidationUtil.trimToNull(supplier.getContactPerson()), 120));
        supplier.setEmail(ValidationUtil.trimToNull(supplier.getEmail()));
        supplier.setPhone(ValidationUtil.trimToNull(supplier.getPhone()));
        supplier.setAddress(ValidationUtil.requireLength(ValidationUtil.trimToNull(supplier.getAddress()), 255));

        if (supplier.getName() == null || supplier.getName().length() < 2 || supplier.getName().length() > 150) {
            errors.put("name", "Supplier name must be between 2 and 150 characters.");
        }
        if (supplier.getEmail() != null && !ValidationUtil.isValidEmail(supplier.getEmail())) {
            errors.put("email", "Enter a valid supplier email address.");
        }
        if (supplier.getPhone() != null && !ValidationUtil.isValidPhone(supplier.getPhone())) {
            errors.put("phone", "Enter a valid phone number.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the supplier details.", errors);
        }
    }
}
