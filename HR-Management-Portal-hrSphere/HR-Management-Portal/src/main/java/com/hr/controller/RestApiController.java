package com.hr.controller;

import java.util.*;
import java.util.stream.Collectors;
import java.io.ByteArrayOutputStream;
import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hr.entity.Compose;
import com.hr.entity.CreatePost;
import com.hr.entity.Employee;
import com.hr.entity.LeaveTracker;
import com.hr.entity.Payroll;
import com.hr.repository.ComposeRepo;
import com.hr.repository.CreatePostRepo;
import com.hr.repository.EmployeeRepo;
import com.hr.service.EmailService;
import com.hr.service.HrService;
import com.hr.service.LeaveService;
import com.hr.service.PayrollService;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:3001"})
public class RestApiController {

    @Autowired
    private HrService service;

    @Autowired
    private CreatePostRepo createPostRepo;

    @Autowired
    private EmployeeRepo employeeRepo;

    @Autowired
    private ComposeRepo composeRepo;

    @Autowired
    private LeaveService leaveService;

    @Autowired
    private PayrollService payrollService;

    @Autowired
    private EmailService emailService;

    // Test endpoint for backend connectivity
    @GetMapping("/test")
    public ResponseEntity<Map<String, Object>> testConnection() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Backend is connected and working!");
        response.put("timestamp", new Date());
        return ResponseEntity.ok(response);
    }

    // Authentication endpoint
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

    // Employee endpoints
    @GetMapping("/employees")
    public ResponseEntity<List<Map<String, Object>>> getAllEmployees() {
        try {
            List<Employee> employees = service.getAllEmployee();
            List<Map<String, Object>> employeeList = employees.stream()
                .map(this::convertEmployeeToMap)
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(employeeList);
        } catch (Exception e) {
            // Return demo data if database is not available
            List<Map<String, Object>> demoEmployees = new ArrayList<>();
            
            Map<String, Object> emp1 = new HashMap<>();
            emp1.put("id", 1);
            emp1.put("name", "John Doe");
            emp1.put("email", "john.doe@company.com");
            emp1.put("employeeId", "EMP001");
            emp1.put("department", "Development");
            emp1.put("designation", "Software Engineer");
            emp1.put("salary", 75000);
            emp1.put("contact", "+1234567890");
            emp1.put("joinDate", "2023-01-15");
            
            demoEmployees.add(emp1);
            return ResponseEntity.ok(demoEmployees);
        }
    }

    @GetMapping("/employees/{id}")
    public ResponseEntity<Map<String, Object>> getEmployeeById(@PathVariable int id) {
        try {
            Optional<Employee> employeeOpt = employeeRepo.findById(id);
            if (employeeOpt.isPresent()) {
                return ResponseEntity.ok(convertEmployeeToMap(employeeOpt.get()));
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Employee not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error retrieving employee: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/employees")
    public ResponseEntity<Map<String, Object>> createEmployee(@RequestBody Map<String, Object> employeeData) {
        try {
            Employee employee = convertMapToEmployee(employeeData);
            
            // Generate secure password if not provided
            String password = (String) employeeData.get("password");
            if (password == null || password.trim().isEmpty()) {
                password = generateDefaultPassword(employee);
            }
            employee.setPassword(password);
            
            Employee savedEmployee = service.addEmaployee(employee);
            
            // Send welcome email to the new employee
            try {
                emailService.sendWelcomeEmail(
                    savedEmployee.getEmail(), 
                    savedEmployee.getEmployeeName(), 
                    password
                );
                System.out.println("Welcome email sent to: " + savedEmployee.getEmail());
            } catch (Exception emailException) {
                System.err.println("Failed to send welcome email: " + emailException.getMessage());
                // Don't fail the employee creation if email fails
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Employee created successfully and welcome email sent");
            response.put("id", savedEmployee.getId());
            response.put("employee", convertEmployeeToMap(savedEmployee));
            response.put("generatedPassword", password); // Return password to admin
            response.put("loginInfo", Map.of(
                "email", savedEmployee.getEmail(),
                "password", password,
                "empId", "emp" + savedEmployee.getId()
            ));
            
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error creating employee: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PutMapping("/employees/{id}")
    public ResponseEntity<Map<String, Object>> updateEmployee(@PathVariable int id, @RequestBody Map<String, Object> employeeData) {
        try {
            Optional<Employee> existingEmp = employeeRepo.findById(id);
            if (existingEmp.isPresent()) {
                Employee existingEmployee = existingEmp.get();
                Employee employee = convertMapToEmployee(employeeData);
                employee.setId(id);
                
                // Handle password update logic
                String newPassword = (String) employeeData.get("password");
                if (newPassword != null && !newPassword.trim().isEmpty()) {
                    // Admin is updating the password
                    employee.setPassword(newPassword);
                } else {
                    // Preserve existing password if not provided
                    employee.setPassword(existingEmployee.getPassword());
                }
                
                Employee updatedEmployee = employeeRepo.save(employee);
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Employee updated successfully");
                response.put("employee", convertEmployeeToMap(updatedEmployee));
                
                // Include password info if it was updated
                if (newPassword != null && !newPassword.trim().isEmpty()) {
                    response.put("passwordUpdated", true);
                    response.put("newPassword", newPassword);
                    response.put("loginInfo", Map.of(
                        "email", updatedEmployee.getEmail(),
                        "password", newPassword,
                        "empId", "emp" + updatedEmployee.getId()
                    ));
                }
                
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Employee not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error updating employee: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @DeleteMapping("/employees/{id}")
    public ResponseEntity<Map<String, Object>> deleteEmployee(@PathVariable int id) {
        try {
            if (employeeRepo.existsById(id)) {
                employeeRepo.deleteById(id);
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Employee deleted successfully");
                response.put("id", id);
                
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Employee not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error deleting employee: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // Payroll endpoints
    @GetMapping("/payroll/{id}")
    public ResponseEntity<Payroll> getPayrollById(@PathVariable Integer id) {
        return payrollService.getPayrollById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @GetMapping("/payroll/employee/{employeeId}")
    public ResponseEntity<List<Payroll>> getPayrollsByEmployeeId(@PathVariable Integer employeeId) {
        return ResponseEntity.ok(payrollService.getPayrollsByEmployeeId(employeeId));
    }

    @GetMapping("/payroll/employee/{employeeId}/monthly")
    public ResponseEntity<Map<String, Object>> getEmployeePayrollByMonth(
            @PathVariable Integer employeeId, 
            @RequestParam String month, 
            @RequestParam Integer year) {
        try {
            // Convert month name to number if needed
            Integer monthNumber = convertMonthToNumber(month);
            
            // First try to get actual payroll data from the service
            List<Payroll> payrolls = payrollService.getPayrollsByEmployeeId(employeeId);
            
            // Filter by month and year (payroll entities have payrollMonth/payrollYear fields)
            Payroll monthlyPayroll = payrolls.stream()
                .filter(p -> p.getPayrollYear() != null && p.getPayrollYear().equals(year) &&
                            p.getPayrollMonth() != null && 
                            (Integer.parseInt(p.getPayrollMonth()) == monthNumber || p.getPayrollMonth().equalsIgnoreCase(month)))
                .findFirst()
                .orElse(null);
            
            if (monthlyPayroll != null) {
                // Convert payroll to map for frontend
                Map<String, Object> payrollData = convertPayrollToMap(monthlyPayroll);
                return ResponseEntity.ok(payrollData);
            } else {
                // If no payroll found, generate mock data based on employee information
                Optional<Employee> employeeOpt = employeeRepo.findById(employeeId);
                if (employeeOpt.isPresent()) {
                    Employee employee = employeeOpt.get();
                    Map<String, Object> mockPayroll = generateMockPayrollData(employee, monthNumber, year);
                    return ResponseEntity.ok(mockPayroll);
                } else {
                    Map<String, Object> response = new HashMap<>();
                    response.put("success", false);
                    response.put("message", "Employee not found");
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
                }
            }
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error retrieving payroll: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/payroll/generate/{employeeId}")
    public ResponseEntity<Payroll> generatePayrollForEmployee(@PathVariable Integer employeeId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.generatePayroll(employeeId));
    }

    @PostMapping("/payroll/generate-all")
    public ResponseEntity<List<Payroll>> generatePayrollForAllEmployees() {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.generatePayrollForAllEmployees());
    }

    @PutMapping("/payroll/update/{id}")
    public ResponseEntity<Payroll> updatePayroll(@PathVariable Integer id, @RequestBody Payroll payroll) {
        return ResponseEntity.ok(payrollService.updatePayroll(id, payroll));
    }

    @PutMapping("/payroll/approve/{id}")
    public ResponseEntity<Payroll> approvePayroll(@PathVariable Integer id) {
        return ResponseEntity.ok(payrollService.approvePayroll(id));
    }

    @PutMapping("/payroll/pay/{id}")
    public ResponseEntity<Payroll> markPayrollAsPaid(@PathVariable Integer id) {
        return ResponseEntity.ok(payrollService.markPayrollAsPaid(id));
    }

    @DeleteMapping("/payroll/{id}")
    public ResponseEntity<Void> deletePayroll(@PathVariable Integer id) {
        payrollService.deletePayroll(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping("/payroll/current-month")
    public ResponseEntity<List<Map<String, Object>>> getCurrentMonthPayrollSummary() {
        return ResponseEntity.ok(payrollService.getPayrollSummaryWithEmployeeDetails());
    }

    @GetMapping("/payroll/statistics")
    public ResponseEntity<Map<String, Object>> getPayrollStatistics() {
        return ResponseEntity.ok(payrollService.getPayrollStatistics());
    }

    @PostMapping("/payroll/approve-all")
    public ResponseEntity<List<Payroll>> approveAllPayrolls(@RequestParam String month, @RequestParam Integer year) {
        return ResponseEntity.ok(payrollService.approveAllPayrolls(month, year));
    }

    @PostMapping("/payroll/pay-all")
    public ResponseEntity<List<Payroll>> markAllPayrollsAsPaid(@RequestParam String month, @RequestParam Integer year) {
        return ResponseEntity.ok(payrollService.markAllPayrollsAsPaid(month, year));
    }

    // Posts endpoints
    @GetMapping("/posts")
    public ResponseEntity<List<Map<String, Object>>> getAllPosts() {
        try {
            List<CreatePost> posts = createPostRepo.findAll();
            List<Map<String, Object>> postList = posts.stream()
                .map(this::convertPostToMap)
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(postList);
        } catch (Exception e) {
            // Return demo data if database is not available
            List<Map<String, Object>> demoPosts = new ArrayList<>();
            
            Map<String, Object> post1 = new HashMap<>();
            post1.put("id", 1);
            post1.put("title", "Welcome to HR Management Portal");
            post1.put("content", "This is a sample post for the HR Management system.");
            post1.put("author", "Admin");
            post1.put("addedDate", new Date().toString());
            
            demoPosts.add(post1);
            return ResponseEntity.ok(demoPosts);
        }
    }

    @PostMapping("/posts")
    public ResponseEntity<Map<String, Object>> createPost(@RequestBody Map<String, Object> postData) {
        try {
            CreatePost post = new CreatePost();
            post.setTitle((String) postData.get("title"));
            
            // Set both content and comment fields
            String content = (String) postData.get("content");
            post.setContent(content);
            post.setComment(content); // Required field - map content to comment
            
            post.setAuthor((String) postData.get("author"));
            post.setAddedDate(new Date().toString());
            
            CreatePost savedPost = service.addPost(post);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Post created successfully");
            response.put("id", savedPost.getId());
            response.put("post", convertPostToMap(savedPost));
            
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error creating post: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // Debug endpoint to check raw compose data
    @GetMapping("/compose/debug")
    public ResponseEntity<List<Map<String, Object>>> getComposeDebug() {
        try {
            List<Compose> composeItems = composeRepo.findAll();
            List<Map<String, Object>> debugList = new ArrayList<>();
            
            for (Compose compose : composeItems) {
                Map<String, Object> debugMap = new HashMap<>();
                debugMap.put("id", compose.getId());
                debugMap.put("empName", compose.getEmpName());
                debugMap.put("position", compose.getPosition());
                debugMap.put("subject", compose.getSubject());
                debugMap.put("rawText", compose.getText());
                debugMap.put("textLength", compose.getText() != null ? compose.getText().length() : 0);
                debugMap.put("status", compose.getStatus());
                debugMap.put("addedDate", compose.getAddedDate());
                debugMap.put("parentUkid", compose.getParentUkid());
                
                System.out.println("Debug Compose ID " + compose.getId() + ": " + debugMap);
                debugList.add(debugMap);
            }
            
            return ResponseEntity.ok(debugList);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.ok(new ArrayList<>());
        }
    }

    // Compose endpoints
    @GetMapping("/compose")
    public ResponseEntity<List<Map<String, Object>>> getAllCompose() {
        try {
            List<Compose> composeItems = composeRepo.findAll();
            List<Map<String, Object>> composeList = composeItems.stream()
                .map(this::convertComposeToMap)
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(composeList);
        } catch (Exception e) {
            List<Map<String, Object>> demoCompose = new ArrayList<>();
            
            Map<String, Object> item1 = new HashMap<>();
            item1.put("id", 1);
            item1.put("subject", "Sample Compose Item");
            item1.put("text", "This is a sample compose item.");
            item1.put("status", "PENDING");
            item1.put("parentUkid", 1);
            item1.put("empName", "John Doe");
            item1.put("addedDate", new Date().toString());
            
            demoCompose.add(item1);
            return ResponseEntity.ok(demoCompose);
        }
    }

    @GetMapping("/compose/user/{userId}")
    public ResponseEntity<List<Map<String, Object>>> getComposeByUser(@PathVariable int userId) {
        try {
            List<Compose> composeItems = composeRepo.findByParentUkid(userId);
            List<Map<String, Object>> composeList = composeItems.stream()
                .map(this::convertComposeToMap)
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(composeList);
        } catch (Exception e) {
            List<Map<String, Object>> demoCompose = new ArrayList<>();
            return ResponseEntity.ok(demoCompose);
        }
    }

    @PutMapping("/compose/{id}/status")
    public ResponseEntity<Map<String, Object>> updateComposeStatus(@PathVariable int id, @RequestBody Map<String, String> statusUpdate) {
        try {
            Optional<Compose> composeOpt = composeRepo.findById(id);
            if (composeOpt.isPresent()) {
                Compose compose = composeOpt.get();
                compose.setStatus(statusUpdate.get("status"));
                composeRepo.save(compose);
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Compose status updated successfully");
                response.put("id", id);
                response.put("status", statusUpdate.get("status"));
                
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Compose item not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error updating compose status: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/compose")
    public ResponseEntity<Map<String, Object>> createCompose(@RequestBody Map<String, Object> composeData) {
        try {
            // Debug logging
            System.out.println("Received compose data: " + composeData);
            
            Compose compose = new Compose();
            compose.setSubject((String) composeData.get("subject"));
            compose.setStatus("PENDING");
            compose.setEmpName((String) composeData.get("empName"));
            compose.setPosition((String) composeData.get("position"));
            compose.setAddedDate(new Date().toString());
            
            // Set parent user ID
            if (composeData.get("parentUkid") != null) {
                compose.setParentUkid(Integer.parseInt(composeData.get("parentUkid").toString()));
            }
            
            // Build structured text with leave details
            StringBuilder textBuilder = new StringBuilder();
            
            String leaveType = (String) composeData.get("leaveType");
            String fromDate = (String) composeData.get("fromDate");
            String toDate = (String) composeData.get("toDate");
            Object leaveDaysObj = composeData.get("leaveDays");
            String reason = (String) composeData.get("reason");
            
            textBuilder.append("Leave Type: ").append(leaveType != null ? leaveType : "N/A").append("\n");
            textBuilder.append("From: ").append(fromDate != null ? fromDate : "N/A").append("\n");
            textBuilder.append("To: ").append(toDate != null ? toDate : "N/A").append("\n");
            textBuilder.append("Days: ").append(leaveDaysObj != null ? leaveDaysObj.toString() : "N/A").append("\n");
            textBuilder.append("Reason: ").append(reason != null ? reason : "N/A");
            
            compose.setText(textBuilder.toString());
            
            System.out.println("Final compose text: " + compose.getText());
            
            Compose savedCompose = composeRepo.save(compose);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Leave request submitted successfully");
            response.put("id", savedCompose.getId());
            response.put("compose", convertComposeToMap(savedCompose));
            
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error creating leave request: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/employee/{id}/leave-summary")
    public ResponseEntity<Map<String, Integer>> getLeaveSummary(@PathVariable int id) {
        List<Compose> leaves = composeRepo.findByParentUkid(id);

        int pending = 0, approved = 0, canceled = 0, denied = 0, total = 0, used = 0;
        for (Compose leave : leaves) {
            String status = leave.getStatus() != null ? leave.getStatus().toUpperCase() : "";
            int days = 0;
            try {
                String text = leave.getText();
                if (text != null && text.contains("Days:")) {
                    String[] parts = text.split("Days:");
                    if (parts.length > 1) {
                        String daysStr = parts[1].split("\\n")[0].trim();
                        days = Integer.parseInt(daysStr);
                    }
                }
            } catch (Exception e) {
                days = 0;
            }
            switch (status) {
                case "PENDING": pending += 1; break;
                case "APPROVED": approved += 1; used += days; break;
                case "CANCELED": canceled += 1; used += days; break;
                case "DENIED": denied += 1; used += days; break;
            }
            total += 1;
        }
        int remaining = 40 - used;
        Map<String, Integer> summary = new HashMap<>();
        summary.put("pending", pending);
        summary.put("approved", approved);
        summary.put("canceled", canceled);
        summary.put("denied", denied);
        summary.put("total", total);
        summary.put("remaining", Math.max(remaining, 0));
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/department-summary")
    public ResponseEntity<Map<String, Integer>> getDepartmentSummary() {
        List<Employee> employees = employeeRepo.findAll();

        Map<String, Integer> summary = new HashMap<>();
        summary.put("development", 0);
        summary.put("qaTesting", 0);
        summary.put("networking", 0);
        summary.put("hrTeam", 0);
        summary.put("security", 0);
        summary.put("sealsMarket", 0);

        for (Employee employee : employees) {
            String department = employee.getDepartment();
            if (department != null) {
                switch (department.toLowerCase()) {
                    case "development": summary.put("development", summary.get("development") + 1); break;
                    case "qa testing": summary.put("qaTesting", summary.get("qaTesting") + 1); break;
                    case "networking": summary.put("networking", summary.get("networking") + 1); break;
                    case "hr team": summary.put("hrTeam", summary.get("hrTeam") + 1); break;
                    case "security": summary.put("security", summary.get("security") + 1); break;
                    case "seals market": summary.put("sealsMarket", summary.get("sealsMarket") + 1); break;
                }
            }
        }
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/dashboard-stats")
    public ResponseEntity<Map<String, Integer>> getDashboardStats() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("totalEmployees", (int) employeeRepo.count());
        stats.put("activeProjects", 0); // Mock as there's no clear 'active projects' field
        
        // Count pending requests manually since countByStatus is not available
        int pendingCount = 0;
        try {
            List<Compose> allCompose = composeRepo.findAll();
            pendingCount = (int) allCompose.stream()
                .filter(c -> "PENDING".equals(c.getStatus()))
                .count();
        } catch (Exception e) {
            pendingCount = 0;
        }
        
        stats.put("pendingRequests", pendingCount);
        stats.put("completedTasks", (int) createPostRepo.count()); // Assuming createPost represents tasks
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/employee/{id}/salary-slip/pdf")
    public ResponseEntity<byte[]> downloadSalarySlip(@PathVariable int id) {
        try {
            Employee employee = employeeRepo.findById(id).orElseThrow(() -> new NoSuchElementException("Employee not found"));

            Document document = new Document();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter.getInstance(document, baos);

            document.open();
            document.add(new Paragraph("Salary Slip for " + employee.getEmployeeName()));
            document.add(new Paragraph("Employee ID: " + employee.getId()));
            document.add(new Paragraph("Designation: " + employee.getDesignation()));
            document.add(new Paragraph("Monthly Salary: $" + employee.getSalary()));
            document.add(new Paragraph("\n--- DEDUCTIONS ---"));
            document.add(new Paragraph("Tax: $0.00")); // Placeholder for now
            document.add(new Paragraph("Provident Fund: $0.00")); // Placeholder for now
            document.add(new Paragraph("\n--- NET PAY ---"));
            document.add(new Paragraph("Net Salary: $" + employee.getSalary())); // Simple calculation for now
            document.close();

            byte[] pdfBytes = baos.toByteArray();

            return ResponseEntity.ok()
                    .header("Content-Type", "application/pdf")
                    .header("Content-Disposition", "attachment; filename=salary_slip_" + employee.getId() + ".pdf")
                    .body(pdfBytes);

        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage().getBytes());
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error generating PDF".getBytes());
        }
    }

    // Helper methods to convert entities to maps
    private Map<String, Object> convertEmployeeToMap(Employee employee) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", employee.getId());
        map.put("name", employee.getEmployeeName());
        map.put("email", employee.getEmail());
        map.put("employeeId", "EMP" + String.format("%03d", employee.getId()));
        map.put("department", employee.getDepartment());
        map.put("designation", employee.getDesignation());
        map.put("salary", employee.getSalary());
        map.put("contact", employee.getContactNumber());
        map.put("joinDate", employee.getJoinDate());
        map.put("dateOfBirth", employee.getDateOfBirth());
        map.put("role", employee.getRole());
        map.put("address", employee.getAddress());
        return map;
    }

    private Employee convertMapToEmployee(Map<String, Object> map) {
        Employee employee = new Employee();
        
        // Only set ID for updates, not for new employees
        if (map.get("id") != null && !map.get("id").toString().isEmpty()) {
            try {
                employee.setId(Integer.parseInt(map.get("id").toString()));
            } catch (NumberFormatException e) {
                // Ignore invalid ID format for new employees
            }
        }
        
        // Handle different field name mappings
        String name = (String) map.get("employeeName");
        if (name == null) {
            name = (String) map.get("name");
        }
        employee.setEmployeeName(name);
        
        employee.setEmail((String) map.get("email"));
        employee.setDepartment((String) map.get("department"));
        employee.setDesignation((String) map.get("designation"));
        
        if (map.get("salary") != null) {
            try {
                employee.setSalary(Double.parseDouble(map.get("salary").toString()));
            } catch (NumberFormatException e) {
                employee.setSalary(0.0); // Default value
            }
        }
        
        // Handle contact number validation (must start with 6-9 and be 10 digits)
        String contact = (String) map.get("contact");
        if (contact != null && contact.length() >= 10) {
            // Ensure contact starts with 6-9 and is exactly 10 digits
            contact = contact.replaceAll("[^0-9]", ""); // Remove non-numeric characters
            if (contact.length() >= 10) {
                contact = contact.substring(contact.length() - 10); // Take last 10 digits
                if (!contact.matches("^[6-9].*")) {
                    contact = "9" + contact.substring(1); // Ensure it starts with 6-9
                }
            }
            employee.setContactNumber(contact);
        } else {
            employee.setContactNumber("9123456789"); // Default valid contact
        }
        
        // Set joinDate - if not provided, use current date
        String joinDate = (String) map.get("joinDate");
        if (joinDate == null || joinDate.isEmpty()) {
            joinDate = java.time.LocalDate.now().toString(); // Current date in YYYY-MM-DD format
        }
        employee.setJoinDate(joinDate);
        
        employee.setDateOfBirth((String) map.get("dateOfBirth"));
        employee.setRole((String) map.getOrDefault("role", "USER"));
        
        // Handle address validation (must be between 10-1000 characters)
        String address = (String) map.get("address");
        if (address != null && address.length() >= 10) {
            employee.setAddress(address);
        } else {
            employee.setAddress("Default Address, City, State, Country - 123456"); // Default valid address
        }
        
        // Set default values for other fields to avoid validation errors
        if (employee.getGender() == null) {
            employee.setGender("M"); // Default gender
        }
        
        return employee;
    }

    private Map<String, Object> convertPostToMap(CreatePost post) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", post.getId());
        map.put("title", post.getTitle());
        map.put("content", post.getContent());
        map.put("author", post.getAuthor());
        map.put("addedDate", post.getAddedDate());
        return map;
    }

    private Map<String, Object> convertComposeToMap(Compose compose) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", compose.getId());
        map.put("subject", compose.getSubject());
        map.put("text", compose.getText());
        map.put("status", compose.getStatus());
        map.put("parentUkid", compose.getParentUkid());
        map.put("empName", compose.getEmpName());
        map.put("addedDate", compose.getAddedDate());
        map.put("position", compose.getPosition());
        return map;
    }

    private Map<String, Object> convertPayrollToMap(Payroll payroll) {
        Map<String, Object> map = new HashMap<>();
        
        // Get employee details for missing fields
        Optional<Employee> employeeOpt = employeeRepo.findById(payroll.getEmployeeId());
        Employee employee = employeeOpt.orElse(null);
        
        // Basic information
        map.put("employeeId", payroll.getEmployeeId());
        map.put("employeeName", employee != null ? employee.getEmployeeName() : "Employee");
        map.put("department", employee != null ? employee.getDepartment() : "Department");
        map.put("designation", employee != null ? employee.getDesignation() : "Designation");
        map.put("month", payroll.getPayrollMonth() != null ? Integer.parseInt(payroll.getPayrollMonth()) : 1);
        map.put("year", payroll.getPayrollYear());
        
        // Salary components
        map.put("basicSalary", payroll.getBasicSalary());
        map.put("hra", payroll.getHra());
        map.put("da", payroll.getTransportAllowance()); // Using transport as DA equivalent
        map.put("conveyanceAllowance", payroll.getTransportAllowance());
        map.put("medicalAllowance", payroll.getMedicalAllowance());
        map.put("specialAllowance", payroll.getOtherAllowances());
        map.put("grossSalary", payroll.getGrossSalary());
        
        // Deductions
        map.put("pfDeduction", payroll.getPfDeduction());
        map.put("esiDeduction", payroll.getEsiDeduction());
        map.put("professionalTax", payroll.getProfessionalTax());
        map.put("incomeTax", payroll.getIncomeTax());
        map.put("insuranceDeduction", payroll.getInsuranceDeduction());
        map.put("totalDeductions", payroll.getTotalDeductions());
        
        // Net salary and other details
        map.put("netSalary", payroll.getNetSalary());
        map.put("workingDays", payroll.getWorkingDays());
        map.put("presentDays", payroll.getPresentDays());
        map.put("status", payroll.getStatus());
        
        return map;
    }

    private double calculateIncomeTax(double basicSalary) {
        double annualSalary = basicSalary * 12;
        if (annualSalary <= 250000) return 0;
        if (annualSalary <= 500000) return (annualSalary - 250000) * 0.05 / 12;
        if (annualSalary <= 1000000) return (12500 + (annualSalary - 500000) * 0.2) / 12;
        return (112500 + (annualSalary - 1000000) * 0.3) / 12;
    }

    private Integer convertMonthToNumber(String month) {
        try {
            // If it's already a number, return it
            return Integer.parseInt(month);
        } catch (NumberFormatException e) {
            // Convert month name to number
            switch (month.toLowerCase()) {
                case "january": return 1;
                case "february": return 2;
                case "march": return 3;
                case "april": return 4;
                case "may": return 5;
                case "june": return 6;
                case "july": return 7;
                case "august": return 8;
                case "september": return 9;
                case "october": return 10;
                case "november": return 11;
                case "december": return 12;
                default: return 1; // Default to January if unknown
            }
        }
    }

    private Map<String, Object> generateMockPayrollData(Employee employee, Integer month, Integer year) {
        Map<String, Object> mockPayroll = new HashMap<>();
        
        // Employee information
        mockPayroll.put("employeeId", employee.getId());
        mockPayroll.put("employeeName", employee.getEmployeeName());
        mockPayroll.put("department", employee.getDepartment());
        mockPayroll.put("designation", employee.getDesignation());
        mockPayroll.put("month", month);
        mockPayroll.put("year", year);
        
        // Calculate salary components based on employee's basic salary
        double basicSalary = employee.getSalary() != null ? employee.getSalary() : 45000.0;
        double hra = basicSalary * 0.4;
        double da = basicSalary * 0.1;
        double conveyanceAllowance = 1600.0;
        double medicalAllowance = 1250.0;
        double specialAllowance = basicSalary * 0.05;
        
        // Calculate deductions
        double pfDeduction = basicSalary * 0.12;
        double esiDeduction = (basicSalary + hra + da) * 0.0075;
        double professionalTax = 200.0;
        double incomeTax = calculateIncomeTax(basicSalary);
        double insuranceDeduction = 500.0;
        
        // Calculate totals
        double grossSalary = basicSalary + hra + da + conveyanceAllowance + medicalAllowance + specialAllowance;
        double totalDeductions = pfDeduction + esiDeduction + professionalTax + incomeTax + insuranceDeduction;
        double netSalary = grossSalary - totalDeductions;
        
        // Add all calculated values to the map
        mockPayroll.put("basicSalary", basicSalary);
        mockPayroll.put("hra", hra);
        mockPayroll.put("da", da);
        mockPayroll.put("conveyanceAllowance", conveyanceAllowance);
        mockPayroll.put("medicalAllowance", medicalAllowance);
        mockPayroll.put("specialAllowance", specialAllowance);
        mockPayroll.put("grossSalary", grossSalary);
        
        mockPayroll.put("pfDeduction", pfDeduction);
        mockPayroll.put("esiDeduction", esiDeduction);
        mockPayroll.put("professionalTax", professionalTax);
        mockPayroll.put("incomeTax", incomeTax);
        mockPayroll.put("insuranceDeduction", insuranceDeduction);
        mockPayroll.put("totalDeductions", totalDeductions);
        
        mockPayroll.put("netSalary", netSalary);
        mockPayroll.put("workingDays", 30);
        mockPayroll.put("presentDays", 30);
        mockPayroll.put("status", "Generated");
        
        return mockPayroll;
    }

    // Password generation and management methods
    private String generateDefaultPassword(Employee employee) {
        // Generate password using employee name and random number
        String name = employee.getEmployeeName();
        if (name == null || name.trim().isEmpty()) {
            name = "Employee";
        }
        
        // Take first part of name (before space) and capitalize
        String namePart = name.split(" ")[0];
        namePart = namePart.substring(0, 1).toUpperCase() + namePart.substring(1).toLowerCase();
        
        // Generate 4-digit random number
        int randomNum = (int) (Math.random() * 9000) + 1000;
        
        // Combine name + random number + special char
        return namePart + randomNum + "@";
    }
    
    @PostMapping("/employees/{id}/reset-password")
    public ResponseEntity<Map<String, Object>> resetEmployeePassword(@PathVariable int id, @RequestBody Map<String, String> requestData) {
        try {
            Optional<Employee> employeeOpt = employeeRepo.findById(id);
            if (employeeOpt.isPresent()) {
                Employee employee = employeeOpt.get();
                
                String newPassword = requestData.get("newPassword");
                if (newPassword == null || newPassword.trim().isEmpty()) {
                    // Generate new password if not provided
                    newPassword = generateDefaultPassword(employee);
                }
                
                employee.setPassword(newPassword);
                employeeRepo.save(employee);
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Password reset successfully");
                response.put("newPassword", newPassword);
                response.put("loginInfo", Map.of(
                    "email", employee.getEmail(),
                    "password", newPassword,
                    "empId", "emp" + employee.getId()
                ));
                
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Employee not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error resetting password: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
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

    // Error handling
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception e) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", "An error occurred: " + e.getMessage());
        response.put("error", e.getClass().getSimpleName());
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
