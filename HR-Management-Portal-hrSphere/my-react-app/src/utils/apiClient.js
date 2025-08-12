// API Client for HMP Project Backend Integration
import axiosInstance from '../config/axios';

class ApiClient {
  constructor() {
    this.axiosInstance = axiosInstance;
  }

  // Generic request method
  async request(endpoint, options = {}) {
    try {
      const response = await this.axiosInstance({
        url: endpoint,
        ...options,
      });
      
      return response.data;
    } catch (error) {
      console.error('API request failed:', error);
      throw error;
    }
  }

  // GET request
  async get(endpoint) {
    return this.request(endpoint, { method: 'GET' });
  }

  // POST request
  async post(endpoint, data) {
    return this.request(endpoint, {
      method: 'POST',
      data,
    });
  }

  // PUT request
  async put(endpoint, data) {
    return this.request(endpoint, {
      method: 'PUT',
      data,
    });
  }

  // DELETE request
  async delete(endpoint) {
    return this.request(endpoint, { method: 'DELETE' });
  }

  // Form data request (for file uploads)
  async postFormData(endpoint, formData) {
    return this.request(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'multipart/form-data' },
      data: formData,
    });
  }

  // Authentication APIs
  auth = {
    login: (credentials) => this.post('/login', credentials),
    logout: () => this.post('/logout'),
    checkSession: () => this.get('/check-session'),
  };

  // Employee Management APIs
  employees = {
    getAll: () => this.get('/hr/employees'),
    getById: (id) => this.get(`/hr/employee/${id}`),
    create: (employeeData) => this.post('/hr/add-employee', employeeData),
    update: (id, employeeData) => this.put(`/hr/update-employee/${id}`, employeeData),
    delete: (id) => this.delete(`/hr/delete-employee/${id}`),
    updateDesignation: (id, designation) => this.put(`/hr/update-designation/${id}`, { designation }),
    approve: (id) => this.put(`/hr/approve-employee/${id}`),
    reject: (id) => this.put(`/hr/reject-employee/${id}`),
  };

  // Dashboard APIs
  dashboard = {
    getStats: () => this.get('/hr/dashboard-stats'),
    getRecentActivities: () => this.get('/hr/recent-activities'),
    getUserStats: (userId) => this.get(`/user/dashboard-stats/${userId}`),
  };

  // Post/Compose APIs
  posts = {
    getAll: () => this.get('/hr/posts'),
    getById: (id) => this.get(`/hr/post/${id}`),
    create: (postData) => this.post('/hr/create-post', postData),
    update: (id, postData) => this.put(`/hr/update-post/${id}`, postData),
    delete: (id) => this.delete(`/hr/delete-post/${id}`),
    getUserPosts: (userId) => this.get(`/user/posts/${userId}`),
  };

  // User Profile APIs
  profile = {
    get: (userId) => this.get(`/user/profile/${userId}`),
    update: (userId, profileData) => this.put(`/user/update-profile/${userId}`, profileData),
    updatePassword: (userId, passwordData) => this.put(`/user/change-password/${userId}`, passwordData),
  };

  // Settings APIs
  settings = {
    get: () => this.get('/hr/settings'),
    update: (settingsData) => this.put('/hr/settings', settingsData),
    getUserSettings: (userId) => this.get(`/user/settings/${userId}`),
    updateUserSettings: (userId, settingsData) => this.put(`/user/settings/${userId}`, settingsData),
  };

  // Status/Notification APIs
  status = {
    getAll: () => this.get('/hr/status'),
    create: (statusData) => this.post('/hr/create-status', statusData),
    update: (id, statusData) => this.put(`/hr/update-status/${id}`, statusData),
    delete: (id) => this.delete(`/hr/delete-status/${id}`),
    getUserStatus: (userId) => this.get(`/user/status/${userId}`),
  };

  // File upload helper
  uploadFile = {
    profilePicture: (userId, file) => {
      const formData = new FormData();
      formData.append('file', file);
      return this.postFormData(`/user/upload-profile-picture/${userId}`, formData);
    },
    document: (file) => {
      const formData = new FormData();
      formData.append('document', file);
      return this.postFormData('/hr/upload-document', formData);
    },
  };
}

// Create and export a singleton instance
const apiClient = new ApiClient();

// Helper function to handle API errors consistently
export const handleApiError = (error, fallbackMessage = 'An error occurred') => {
  console.error('API Error:', error);
  
  if (error.message.includes('401')) {
    // Handle unauthorized - redirect to login
    window.location.href = '/login';
    return 'Session expired. Please login again.';
  } else if (error.message.includes('403')) {
    return 'You do not have permission to perform this action.';
  } else if (error.message.includes('404')) {
    return 'The requested resource was not found.';
  } else if (error.message.includes('500')) {
    return 'Server error. Please try again later.';
  }
  
  return error.message || fallbackMessage;
};

// Helper function to format API responses
export const formatApiResponse = (response, successMessage = 'Operation completed successfully') => {
  if (response && typeof response === 'object' && response.success !== undefined) {
    return {
      success: response.success,
      message: response.message || (response.success ? successMessage : 'Operation failed'),
      data: response.data || response
    };
  }
  
  return {
    success: true,
    message: successMessage,
    data: response
  };
};

export default apiClient;
