import React, { useState, useEffect } from 'react';
import { employeeAPI } from './services/api';
import { showErrorMessage } from './utils/utils';
import ProfilePicture from './components/ProfilePicture';

function MyProfile() {
  const [employee, setEmployee] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchUserProfile = async () => {
      try {
        // Get user data from localStorage
        const userData = JSON.parse(localStorage.getItem('user') || '{}');
        console.log('UserData from localStorage:', userData);
        
        if (userData.id) {
          try {
            // Fetch detailed employee data from API
            const employeeData = await employeeAPI.getById(userData.id);
            console.log('Employee data from API:', employeeData);
            
            // Handle different possible API response structures
            const empData = employeeData.data || employeeData;
            
            setEmployee({
              id: empData.id || userData.id,
              employeeName: empData.employeeName || empData.name || userData.name || userData.employeeName,
              designation: empData.designation || userData.designation || userData.role,
              email: empData.email || userData.email,
              dateOfBirth: empData.dateOfBirth || empData.dob || 'Not specified',
              mobileNumber: empData.mobileNumber || empData.contact || empData.phone || 'Not specified',
              department: empData.department || userData.department || 'Not specified',
              currentAddress: empData.currentAddress || empData.address || 'Not specified',
              permanentAddress: empData.permanentAddress || empData.address || 'Not specified',
              salary: empData.salary ? `₹${empData.salary.toLocaleString()}` : 'Not specified',
              joinDate: empData.joinDate || empData.joiningDate ? new Date(empData.joinDate || empData.joiningDate).toLocaleDateString() : 'Not specified',
              profilePicture: empData.profilePicture || empData.profileImage || null
            });
          } catch (apiError) {
            console.warn('API call failed, using localStorage data:', apiError);
            // Use localStorage data if API fails
            setEmployee({
              id: userData.id,
              employeeName: userData.name || userData.employeeName || 'User',
              designation: userData.designation || userData.role || 'Employee',
              email: userData.email || 'Not specified',
              dateOfBirth: 'Not specified',
              mobileNumber: 'Not specified',
              department: userData.department || 'Not specified',
              currentAddress: 'Not specified',
              permanentAddress: 'Not specified',
              salary: 'Not specified',
              joinDate: 'Not specified',
              profilePicture: null
            });
          }
        } else {
          // Fallback to localStorage data when no ID
          setEmployee({
            id: null,
            employeeName: userData.name || userData.employeeName || 'User',
            designation: userData.designation || userData.role || 'Employee',
            email: userData.email || 'Not specified',
            dateOfBirth: 'Not specified',
            mobileNumber: 'Not specified',
            department: userData.department || 'Not specified',
            currentAddress: 'Not specified',
            permanentAddress: 'Not specified',
            salary: 'Not specified',
            joinDate: 'Not specified',
            profilePicture: null
          });
        }
      } catch (error) {
        console.error('Error in fetchUserProfile:', error);
        showErrorMessage('Error', 'Failed to load profile data');
        
        // Ultimate fallback
        setEmployee({
          id: null,
          employeeName: 'User',
          designation: 'Employee',
          email: 'Not specified',
          dateOfBirth: 'Not specified',
          mobileNumber: 'Not specified',
          department: 'Not specified',
          currentAddress: 'Not specified',
          permanentAddress: 'Not specified',
          salary: 'Not specified',
          joinDate: 'Not specified',
          profilePicture: null
        });
      } finally {
        setLoading(false);
      }
    };

    fetchUserProfile();
  }, []);

  if (loading) {
    return (
      <section>
        <div className="row">
          <div className="col-md-6 offset-md-3 mt-3">
            <div className="card">
              <div className="card-body text-center">
                <div className="spinner-border" role="status">
                  <span className="visually-hidden">Loading...</span>
                </div>
                <p className="mt-2">Loading profile...</p>
              </div>
            </div>
          </div>
        </div>
      </section>
    );
  }

  if (!employee) {
    return (
      <section>
        <div className="row">
          <div className="col-md-6 offset-md-3 mt-3">
            <div className="card">
              <div className="card-body text-center">
                <p>Unable to load profile data.</p>
              </div>
            </div>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section>
      <div className="row">
        <div className="col-md-6 offset-md-3 mt-3">
          <div className="card">
            <div className="card-body">
              <div className="container text-center">
                <ProfilePicture 
                  src={employee.profilePicture}
                  alt={employee.employeeName}
                  size={120}
                  className="mb-3"
                />
                <h5 className="mb-2">{employee.employeeName}</h5>
                <p className="text-muted mb-3"><i>{employee.designation}</i></p>
                <hr />
              </div>
              <table className="table">
                <tbody>
                  <tr>
                    <th scope="row">1</th>
                    <td><b>Email</b></td>
                    <td>{employee.email}</td>
                  </tr>
                  <tr>
                    <th scope="row">2</th>
                    <td><b>Date of Birth </b></td>
                    <td>{employee.dateOfBirth}</td>
                  </tr>
                  <tr>
                    <th scope="row">3</th>
                    <td><b>Mobile Number </b></td>
                    <td>{employee.mobileNumber}</td>
                  </tr>
                  <tr>
                    <th scope="row">4</th>
                    <td><b>Department</b></td>
                    <td>{employee.department}</td>
                  </tr>
                  <tr>
                    <th scope="row">5</th>
                    <td><b>Current Address</b></td>
                    <td>{employee.currentAddress}</td>
                  </tr>
                  <tr>
                    <th scope="row">6</th>
                    <td><b>Permanent Address</b></td>
                    <td>{employee.permanentAddress}</td>
                  </tr>
                </tbody>
              </table>
              <div className="text-center mt-4">
                <button 
                  className="btn btn-primary"
                  onClick={() => {
                    const userData = JSON.parse(localStorage.getItem('user') || '{}');
                    const userId = userData.id; // Get user ID from localStorage
                    if (userId) {
                      window.open(`/api/employee/${userId}/salary-slip/pdf`, '_blank');
                    } else {
                      console.error("User ID not found in localStorage.");
                      alert("Could not retrieve user ID for salary slip.");
                    }
                  }}
                >
                  Download Salary Slip
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}

export default MyProfile; 