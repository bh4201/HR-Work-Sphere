import React, { useState } from 'react';
import { authAPI } from './services/api';

function PasswordDebug() {
  const [response, setResponse] = useState(null);
  const [loading, setLoading] = useState(false);

  const testPasswordChange = async () => {
    setLoading(true);
    try {
      // Get user data from localStorage
      const userData = JSON.parse(localStorage.getItem('user') || '{}');
      console.log('Current user data:', userData);
      
      const testData = {
        userId: '1', // Test with ID 1
        currentPassword: 'admin', // Test with demo password
        newPassword: 'newpass123'
      };
      
      console.log('Sending test request:', testData);
      const result = await authAPI.changePassword(testData);
      console.log('Test response:', result);
      setResponse(result);
    } catch (error) {
      console.error('Test error:', error);
      setResponse({ error: error.message, details: error.response?.data });
    } finally {
      setLoading(false);
    }
  };

  const checkUserData = () => {
    const userData = JSON.parse(localStorage.getItem('user') || '{}');
    console.log('Current localStorage user:', userData);
    setResponse({ userData });
  };

  return (
    <div style={{ padding: '20px', border: '1px solid #ccc', margin: '20px' }}>
      <h3>Password Change Debug</h3>
      
      <button onClick={checkUserData} className="btn btn-info me-2">
        Check User Data
      </button>
      
      <button onClick={testPasswordChange} disabled={loading} className="btn btn-warning">
        {loading ? 'Testing...' : 'Test Password Change'}
      </button>
      
      {response && (
        <div style={{ marginTop: '20px', padding: '10px', backgroundColor: '#f5f5f5' }}>
          <h4>Response:</h4>
          <pre>{JSON.stringify(response, null, 2)}</pre>
        </div>
      )}
    </div>
  );
}

export default PasswordDebug;
