import React, { useState, useEffect } from 'react';
import { jsPDF } from 'jspdf';
import { fetchUserPayrollData } from '../services/api';

function PayrollGeneration() {
  const [userList, setUserList] = useState([]);
  const [selectedUser, setSelectedUser] = useState(null);
  const [payrollData, setPayrollData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    // Fetch user list for selection
    async function fetchUsers() {
      try {
        // Assuming an endpoint to fetch users exists
        const response = await fetch('/api/users');
        const data = await response.json();
        setUserList(data);
      } catch (err) {
        console.error('Error fetching users:', err);
      }
    }
    fetchUsers();
  }, []);

  const calculateDeductions = (grossPay) => {
    const pfDeduction = grossPay * 0.12; // 12%
    const insuranceDeduction = grossPay * 0.02; // 2%
    const totalDeductions = pfDeduction + insuranceDeduction;
    const netPay = grossPay - totalDeductions;
    return { pfDeduction, insuranceDeduction, totalDeductions, netPay };
  };

  const handleUserChange = async (e) => {
    const userId = e.target.value;
    setSelectedUser(userId);
    setPayrollData(null);
    setError(null);
    if (!userId) return;

    setLoading(true);
    try {
      // Fetch payroll data (basic salary etc.) for user
      const data = await fetchUserPayrollData(userId);
      if (data && data.grossPay) {
        const deductions = calculateDeductions(data.grossPay);
        setPayrollData({ ...data, ...deductions });
      } else {
        setError('Payroll data not available for selected user');
      }
    } catch (err) {
      console.error('Error fetching payroll data:', err);
      setError('Failed to fetch payroll data');
    } finally {
      setLoading(false);
    }
  };

  const handleDownloadPDF = () => {
    if (!payrollData) return;
    const doc = new jsPDF();

    doc.setFontSize(22);
    doc.text('Payroll Statement', 20, 20);

    doc.setFontSize(14);
    doc.text(`Employee: ${payrollData.empName}`, 20, 40);
    doc.text(`Position: ${payrollData.position}`, 20, 50);
    doc.text(`Gross Pay: ₹${payrollData.grossPay.toFixed(2)}`, 20, 60);
    doc.text(`PF Deduction (12%): ₹${payrollData.pfDeduction.toFixed(2)}`, 20, 70);
    doc.text(`Insurance Deduction (2%): ₹${payrollData.insuranceDeduction.toFixed(2)}`, 20, 80);
    doc.text(`Net Pay: ₹${payrollData.netPay.toFixed(2)}`, 20, 90);

    doc.save(`Payroll_${payrollData.empName.replace(/\s+/g, '_')}.pdf`);
  };

  return (
    <div className="payroll-generation container p-4">
      <h2>Payroll Generation</h2>
      <div className="mb-3">
        <label htmlFor="userSelect" className="form-label">Select Employee:</label>
        <select id="userSelect" className="form-select" value={selectedUser || ''} onChange={handleUserChange}>
          <option value="">-- Select User --</option>
          {userList.map(user => (
            <option key={user.id} value={user.id}>{user.name} - {user.position}</option>
          ))}
        </select>
      </div>
      {loading && <div>Loading payroll data...</div>}
      {error && <div className="text-danger">{error}</div>}
      {payrollData && (
        <div className="payroll-summary card p-3">
          <p><strong>Employee:</strong> {payrollData.empName}</p>
          <p><strong>Position:</strong> {payrollData.position}</p>
          <p><strong>Gross Pay:</strong> ₹{payrollData.grossPay.toFixed(2)}</p>
          <p><strong>Provident Fund Deduction (12%):</strong> ₹{payrollData.pfDeduction.toFixed(2)}</p>
          <p><strong>Insurance Deduction (2%):</strong> ₹{payrollData.insuranceDeduction.toFixed(2)}</p>
          <p><strong>Net Pay:</strong> ₹{payrollData.netPay.toFixed(2)}</p>
          <button className="btn btn-primary mt-3" onClick={handleDownloadPDF}>Download PDF</button>
        </div>
      )}
    </div>
  );
}

export default PayrollGeneration;

