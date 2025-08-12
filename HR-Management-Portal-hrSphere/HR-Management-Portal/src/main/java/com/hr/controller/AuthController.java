package com.hr.controller;

import java.util.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hr.entity.Employee;
import com.hr.repository.EmployeeRepo;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:3001"})
public class AuthController {

    @Autowired
    private EmployeeRepo employeeRepo;

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credentials) {
        String username = credentials.get("username");
        String password = credentials.get("password");
        
        Map<String, Object> response = new HashMap<>();
        Employee employee = null;
        
        try {
            // First, try to authenticate using email and password
            if (username.contains("@")) {
                // Email-based authentication
                employee = employeeRepo.findByEmailAndPassword(username, password);
            } else if (username.startsWith("emp")) {
                // Employee ID-based authentication (format like "emp123")
                String empId = username.substring(3);
                int employeeId = Integer.parseInt(empId);
                employee = employeeRepo.findByIdAndPassword(employeeId, password);
            }
            
            if (employee != null) {
                Map<String, Object> user = new HashMap<>();
                user.put("id", employee.getId());
                user.put("username", username);
                user.put("role", employee.getRole());
                user.put("name", employee.getEmployeeName());
                user.put("designation", employee.getDesignation());
                user.put("email", employee.getEmail());
                
                response.put("success", true);
                response.put("message", "Login successful");
                response.put("user", user);
                response.put("token", "jwt-token-" + System.currentTimeMillis()); // Replace with actual JWT
                
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Invalid credentials");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
        } catch (Exception e) {
            // Fallback for demo authentication
            if (("admin".equals(username) && "admin".equals(password)) || 
                ("user".equals(username) && "user".equals(password))) {
                
                Map<String, Object> user = new HashMap<>();
                user.put("id", 1);
                user.put("username", username);
                user.put("role", username.equals("admin") ? "ADMIN" : "USER");
                user.put("name", username.equals("admin") ? "Administrator" : "User");
                user.put("designation", username.equals("admin") ? "HR Manager" : "Employee");
                
                response.put("success", true);
                response.put("message", "Login successful (demo mode)");
                response.put("user", user);
                response.put("token", "demo-token-" + System.currentTimeMillis());
                
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Invalid credentials");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(@RequestBody Map<String, String> passwordData) {
        System.out.println("Received password change request: " + passwordData);
        try {
            String userIdStr = passwordData.get("userId");
            String currentPassword = passwordData.get("currentPassword");
            String newPassword = passwordData.get("newPassword");
            
            System.out.println("UserID: " + userIdStr + ", CurrentPassword provided: " + (currentPassword != null) + ", NewPassword provided: " + (newPassword != null));
            
            if (userIdStr == null || currentPassword == null || newPassword == null) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Missing required fields");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }
            
            int userId = Integer.parseInt(userIdStr);
            
            // Check if this is a demo user (userId 1 is typically demo)
            if (userId == 1) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Cannot change password for demo users. Please create a real employee account first.");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }
            
            Optional<Employee> employeeOpt = employeeRepo.findById(userId);
            
            if (employeeOpt.isPresent()) {
                Employee employee = employeeOpt.get();
                
                System.out.println("Found employee: " + employee.getEmployeeName() + ", stored password: " + employee.getPassword());
                
                // Verify current password
                if (!currentPassword.equals(employee.getPassword())) {
                    Map<String, Object> response = new HashMap<>();
                    response.put("success", false);
                    response.put("message", "Current password is incorrect");
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
                }
                
                // Update password
                employee.setPassword(newPassword);
                employeeRepo.save(employee);
                
                System.out.println("Password updated successfully for user: " + employee.getEmployeeName());
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Password changed successfully");
                
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Employee record not found in database. Please contact admin to create your employee profile first.");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error changing password: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
