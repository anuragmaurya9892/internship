package com.msmepulse.service;

import com.msmepulse.dao.BusinessDAO;
import com.msmepulse.dao.CategoryDAO;
import com.msmepulse.dao.UserDAO;
import com.msmepulse.exception.AppException;
import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Business;
import com.msmepulse.model.Category;
import com.msmepulse.model.User;
import com.msmepulse.util.DBConnection;
import com.msmepulse.util.PasswordUtil;
import com.msmepulse.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AuthService {
    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "General", "Groceries", "Electronics", "Apparel", "Hardware", "Stationery"
    );

    private final BusinessDAO businessDAO = new BusinessDAO();
    private final UserDAO userDAO = new UserDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    public User registerBusinessOwner(String businessName, String businessType, String ownerName,
                                      String email, String mobile, String password, String confirmPassword,
                                      String address) {
        Map<String, String> errors = new LinkedHashMap<>();

        String cleanBusinessName = ValidationUtil.trimToNull(businessName);
        String cleanBusinessType = ValidationUtil.trimToNull(businessType);
        String cleanOwnerName = ValidationUtil.trimToNull(ownerName);
        String cleanEmail = ValidationUtil.trimToNull(email);
        String cleanMobile = ValidationUtil.trimToNull(mobile);
        String cleanAddress = ValidationUtil.trimToNull(address);

        if (cleanBusinessName == null || cleanBusinessName.length() < 2 || cleanBusinessName.length() > 150) {
            errors.put("businessName", "Business name must be between 2 and 150 characters.");
        }
        if (cleanBusinessType == null || cleanBusinessType.length() > 60) {
            errors.put("businessType", "Please select or enter a valid business type.");
        }
        if (cleanOwnerName == null || cleanOwnerName.length() < 2 || cleanOwnerName.length() > 120) {
            errors.put("ownerName", "Owner full name must be between 2 and 120 characters.");
        }
        if (!ValidationUtil.isValidEmail(cleanEmail)) {
            errors.put("email", "Enter a valid email address (e.g., owner@business.in).");
        }
        if (!ValidationUtil.isValidPhone(cleanMobile)) {
            errors.put("mobile", "Enter a valid mobile number (7 to 20 digits).");
        }
        if (!ValidationUtil.isValidPassword(password)) {
            errors.put("password", "Password must be at least 8 characters and contain both letters and numbers.");
        }
        if (confirmPassword != null && !confirmPassword.equals(password)) {
            errors.put("confirmPassword", "Passwords do not match.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted registration fields.", errors);
        }

        if (userDAO.findByEmail(cleanEmail) != null) {
            throw new DuplicateRecordException("email", "An account with this email address already exists.");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Business business = new Business();
            business.setName(cleanBusinessName);
            business.setBusinessType(cleanBusinessType);
            business.setAddress(ValidationUtil.requireLength(cleanAddress, 255));
            business.setPhone(cleanMobile);
            business.setEmail(cleanEmail.toLowerCase());
            business.setStatus("ACTIVE");
            long businessId = businessDAO.create(conn, business);

            User user = new User();
            user.setBusinessId(businessId);
            user.setFullName(cleanOwnerName);
            user.setEmail(cleanEmail.toLowerCase());
            user.setPasswordHash(PasswordUtil.hashPassword(password));
            user.setMobile(cleanMobile);
            user.setRole("OWNER");
            user.setStatus("ACTIVE");
            userDAO.create(conn, user);

            for (String catName : DEFAULT_CATEGORIES) {
                Category cat = new Category();
                cat.setBusinessId(businessId);
                cat.setName(catName);
                cat.setActive(true);
                categoryDAO.create(conn, cat);
            }

            conn.commit();
            return user;
        } catch (DuplicateRecordException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Registration could not be completed. Please try again.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    public AuthResult authenticate(String email, String password) {
        String cleanEmail = ValidationUtil.trimToNull(email);
        if (cleanEmail == null || ValidationUtil.isBlank(password)) {
            throw new ValidationException("Invalid email or password.");
        }

        User user = userDAO.findByEmail(cleanEmail);
        if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new ValidationException("Invalid email or password.");
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ValidationException("Your user account is currently inactive or suspended.");
        }

        Business business = businessDAO.findById(user.getBusinessId());
        if (business == null || !"ACTIVE".equalsIgnoreCase(business.getStatus())) {
            throw new ValidationException("This business account is currently suspended. Please contact administrator.");
        }

        return new AuthResult(user, business);
    }

    public Business getBusiness(long businessId) {
        return businessDAO.findById(businessId);
    }

    public User getActiveUser(long userId, long businessId) {
        return userDAO.findByIdAndBusiness(userId, businessId);
    }

    public record AuthResult(User user, Business business) {}
}
